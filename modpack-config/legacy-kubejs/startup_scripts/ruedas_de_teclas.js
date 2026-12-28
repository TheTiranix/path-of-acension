// Ruedas de funciones de ControlFlex con teclado: mantener la tecla, apuntar con el mouse y soltar (o hacer clic). Escape cancela.
// ControlFlex solo ejecuta la funcion elegida si hay un mando conectado; esto la ejecuta cuando no lo hay.
if (Platform.isClientEnvironment() && Platform.isLoaded('controlflex')) {
  let $RMinecraft = Java.loadClass('net.minecraft.client.Minecraft')
  let $RControlFlex = Java.loadClass('com.ifels.controlflex.ControlFlex')
  let $RTeclas = Java.loadClass('com.ifels.controlflex.compat.ModCompatManager')
  let $RForge = Java.loadClass('net.minecraftforge.client.ForgeHooksClient')
  let $RInput = Java.loadClass('com.mojang.blaze3d.platform.InputConstants')
  let CENTRO = 22 // con el mouse a menos de esta distancia del centro no se elige nada
  let VUELTA = 6.283185307179586 // el Math de KubeJS no trae PI
  let elegida = null, apretada = null, ticks = 0, roto = false

  let rueda = mc => {
    var pantalla = mc.screen, ventana, accion, tecla, x, y, ranuras, n, i, boton
    if (apretada != null && --ticks <= 0) {
      apretada.controlflex$setPressed(false)
      apretada = null
    }
    if (pantalla != null && String(pantalla.getClass().getName()) == 'com.ifels.controlflex.gui.radial.RadialMenuScreen') {
      elegida = null
      ventana = mc.getWindow()
      x = mc.mouseHandler.xpos() * ventana.getGuiScaledWidth() / ventana.getScreenWidth() - ventana.getGuiScaledWidth() / 2
      y = mc.mouseHandler.ypos() * ventana.getGuiScaledHeight() / ventana.getScreenHeight() - ventana.getGuiScaledHeight() / 2
      ranuras = pantalla.getMenu().getSlots()
      n = ranuras.size()
      if (n == 0 || x * x + y * y < CENTRO * CENTRO || $RControlFlex.getInputPoller().getControllerState().isConnected) return
      i = (Math.round((Math.atan2(y, x) / VUELTA + 0.25) * n) + n) % n
      elegida = String(ranuras.get(i).actionId())
      boton = pantalla.children().get(i)
      pantalla.mouseMoved(boton.getX() + boton.getWidth() / 2, boton.getY() + boton.getHeight() / 2) // la resalta
    } else if (elegida != null) {
      accion = elegida
      elegida = null
      if (pantalla != null || accion.indexOf('key.') != 0 || $RInput.isKeyDown(mc.getWindow().getWindow(), 256)) return
      accion = accion.substring(4)
      if (accion == 'advancements') tecla = mc.options.keyAdvancements
      else if (accion == 'toggle_perspective') tecla = mc.options.keyTogglePerspective
      else tecla = $RTeclas.getInstance().getKeyMappingForAction(accion)
      if (tecla == null) return
      tecla.controlflex$setPressed(true)
      apretada = tecla
      ticks = 3
      $RForge.onKeyInput(0, 0, 1, 0) // hay mods (Valoria) que solo miran su tecla cuando llega un evento de teclado
    }
  }

  ForgeEvents.onEvent('net.minecraftforge.event.TickEvent$ClientTickEvent', event => {
    if (roto || String(event.phase) != 'END') return
    try { rueda($RMinecraft.getInstance()) } catch (e) { // KubeJS no atrapa los errores de aca: sin esto se cierra el juego
      roto = true
      console.error('Ruedas de teclas apagadas por un error: ' + e)
    }
  })
}
