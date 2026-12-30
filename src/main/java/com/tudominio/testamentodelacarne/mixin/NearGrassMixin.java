// Copyright (c) 2026 Agustin (TheTiranix). All rights reserved. See LICENSE.txt.
package com.tudominio.testamentodelacarne.mixin;

import com.mojang.blaze3d.preprocessor.GlslPreprocessor;
import com.mojang.blaze3d.shaders.Program;
import java.io.InputStream;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * El pasto y las plantas que quedan pegados a la camara se deshacen en puntitos, para que no tapen la vista (a una rata humana le llegan a los ojos). Se agrega al
 * sombreado de los pastos y plantas de KJ Foliage; con un paquete de shaders los dibuja el paquete y no se nota.
 */
@Mixin(Program.class)
public abstract class NearGrassMixin {
    @ModifyVariable(method = "m_166612_", at = @At(value = "INVOKE_ASSIGN", target = "Lorg/apache/commons/io/IOUtils;toString(Ljava/io/InputStream;Ljava/nio/charset/Charset;)Ljava/lang/String;"), ordinal = 2, remap = false, require = 0)
    private static String testamentodelacarne$fade(String source, Program.Type type, String name, InputStream in, String where, GlslPreprocessor preprocessor) {
        if (type != Program.Type.FRAGMENT || source == null || !(name.contains("kj_grass") || name.equals("rendertype_cutout") || name.equals("rendertype_cutout_mipped"))) {
            return source;
        }
        // a menos de 0.5 bloques no queda nada, y desde 1.7 esta entero; la trama es de 4x4 pixeles
        return source.replaceFirst("void\\s+main\\s*\\(\\s*\\)\\s*\\{", "void main() {\n    ivec2 tcCell = ivec2(gl_FragCoord.xy) & 3;\n"
                + "    float tcGrain = float((tcCell.x ^ tcCell.y) * 8 + tcCell.y * 4 + ((tcCell.x ^ tcCell.y) >> 1) * 2 + (tcCell.y >> 1)) / 40.0;\n"
                + "    if (tcGrain >= clamp((1.0 / gl_FragCoord.w - 0.5) / 1.2, 0.0, 1.0)) discard;\n");
    }
}
