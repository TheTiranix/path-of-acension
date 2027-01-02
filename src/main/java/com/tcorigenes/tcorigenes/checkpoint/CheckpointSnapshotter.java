// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tcorigenes.tcorigenes.checkpoint;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Copia real del mundo por cada punto de guardado, para poder "cargar un save" de verdad (ver
 * WorldRestoreManager): sin esto, un punto de guardado solo reubicaba jugadores, pero el mundo (bloques
 * rotos, mobs muertos, cofres saqueados) seguia como estaba. La copia corre en un hilo aparte para no
 * trabar el server; antes se fuerza un guardado sincronico para que la copia sea lo mas consistente posible
 * (un mod no puede garantizar una foto 100% atomica de un mundo que sigue corriendo).
 */
public final class CheckpointSnapshotter {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final String SNAPSHOTS_DIR_NAME = "checkpoint_snapshots";

    /** Las copias que se estan haciendo ahora. */
    private static final Set<UUID> COPYING = ConcurrentHashMap.newKeySet();

    private CheckpointSnapshotter() {
    }

    private static Path snapshotsDir(MinecraftServer server) {
        return server.getServerDirectory().toPath().resolve(SNAPSHOTS_DIR_NAME);
    }

    /** Copia oculta del mundo al "Guardar y salir" (no aparece en el juego ni en la lista de saves). */
    public static Path autosavePath(MinecraftServer server) {
        return snapshotsDir(server).resolve("autosave_salida");
    }

    public static Path snapshotPathFor(MinecraftServer server, UUID checkpointId) {
        return snapshotsDir(server).resolve(checkpointId.toString());
    }

    /** El save inicial automatico de este mundo (no es un punto de cama: no aparece en la lista), o null si no tiene o todavia se esta copiando. */
    public static Path initialPath(MinecraftServer server) {
        UUID id = CheckpointSavedData.get(server).initialId;
        Path path = id == null ? null : snapshotPathFor(server, id);
        return path != null && Files.isDirectory(path) ? path : null;
    }

    /** Guarda todo (sincronico, es un evento raro) y despues copia el mundo entero a la carpeta del
     *  snapshot en un hilo aparte, para no congelar el server con mundos grandes. */
    public static void takeSnapshotAsync(MinecraftServer server, UUID checkpointId) {
        if (!COPYING.add(checkpointId)) {
            return;
        }
        server.saveEverything(false, true, true);
        // como /save-off: si el juego escribe mientras se copia, un chunk puede quedar cortado en la copia, y al cargarla se regenera de cero
        server.getAllLevels().forEach(level -> level.noSave = true);
        Path worldRoot = server.getWorldPath(LevelResource.ROOT);
        Path dest = snapshotPathFor(server, checkpointId);
        Thread thread = new Thread(() -> {
            // se copia con otro nombre: la carpeta definitiva solo existe si la copia termino
            Path partial = dest.resolveSibling(checkpointId + ".parcial");
            try {
                deleteTree(partial);
                copyTree(worldRoot, partial, false);
                deleteTree(dest);
                rename(partial, dest);
                LOGGER.info("[tcorigenes] Punto de guardado {}: copia del mundo lista en {}", checkpointId, dest);
            } catch (IOException e) {
                LOGGER.error("[tcorigenes] No se pudo copiar el mundo para el punto de guardado {}", checkpointId, e);
            } finally {
                COPYING.remove(checkpointId);
                if (!isCopying()) {
                    server.getAllLevels().forEach(level -> level.noSave = false);
                }
            }
        }, "tcorigenes-checkpoint-snapshot");
        thread.setDaemon(true);
        thread.start();
    }

    /** En Windows el antivirus puede tener abierto por un momento un archivo recien copiado, y asi la carpeta no se deja renombrar. */
    private static void rename(Path from, Path to) throws IOException {
        for (int attempt = 0; ; attempt++) {
            try {
                Files.move(from, to);
                return;
            } catch (IOException e) {
                if (attempt >= 60) {
                    throw e;
                }
                pause(500);
            }
        }
    }

    public static boolean isCopying() {
        return !COPYING.isEmpty();
    }

    /** Espera a que terminen las copias, hasta un minuto: el mundo se esta por guardar y cerrar, y una copia a medio hacer saldria mezclada. */
    public static void awaitCopies() {
        for (int i = 0; i < 600 && isCopying(); i++) {
            pause(100);
        }
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public static void deleteSnapshot(MinecraftServer server, UUID checkpointId) {
        deleteTree(snapshotPathFor(server, checkpointId));
    }

    /** Reemplaza worldRoot por la copia del snapshot. Sincronico: se llama con el mundo ya cerrado
     *  (ver ClientWorldRestore), nunca mientras el server sigue corriendo. */
    public static void restoreFromSnapshot(Path worldRoot, Path snapshot) throws IOException {
        mirror(snapshot, worldRoot, true);
    }

    /** Deja dest igual que source tocando solo lo que cambio: lo que tiene el mismo largo y la misma fecha ya esta. strict: si un archivo no se puede copiar, falla (se reintenta). */
    public static void mirror(Path source, Path dest, boolean strict) throws IOException {
        copyTree(source, dest, strict);
        List<Path> there;
        try (var walk = Files.walk(dest)) {
            there = walk.sorted(Comparator.reverseOrder()).toList(); // primero lo de adentro de cada carpeta
        }
        for (Path path : there) {
            if (!Files.exists(source.resolve(dest.relativize(path).toString()))) {
                Files.delete(path);
            }
        }
    }

    private static void copyTree(Path source, Path dest, boolean strict) throws IOException {
        Files.createDirectories(dest);
        Files.walkFileTree(source, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Files.createDirectories(dest.resolve(source.relativize(dir)));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                // session.lock lo tiene abierto el server: no hace falta copiarlo (no forma parte del mundo en si).
                if (file.getFileName().toString().equals("session.lock")) {
                    return FileVisitResult.CONTINUE;
                }
                Path to = dest.resolve(source.relativize(file));
                try {
                    if (!Files.exists(to) || Files.size(to) != attrs.size() || !Files.getLastModifiedTime(to).equals(attrs.lastModifiedTime())) {
                        Files.copy(file, to, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
                    }
                } catch (IOException e) {
                    if (strict) {
                        throw e;
                    }
                    LOGGER.warn("[tcorigenes] No se pudo copiar {} al snapshot", file, e);
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }

    public static void deleteTree(Path dir) {
        if (!Files.exists(dir)) {
            return;
        }
        try {
            Files.walkFileTree(dir, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    Files.delete(file);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path directory, IOException exc) throws IOException {
                    Files.delete(directory);
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            LOGGER.warn("[tcorigenes] No se pudo borrar el snapshot viejo {}", dir, e);
        }
    }
}
