# Trazo GP

Juego de carreras de "dibujar la trazada" para Android, original (nombre, circuitos, coches y gráficos propios; no usa nada de DrawRace 2).

* Dibujas con el dedo UNA vuelta completa y tu coche la sigue; cuanto más suave la trazada, más rápido va.
* 12 circuitos, garaje con mejoras de coche y monedas.
* **Tubo de turbo/nitro**: manténlo pulsado en las rectas; en curva derrapas y pierdes tiempo.
* **Modo LOCAL (hotseat) de 2 a 4 jugadores**: cada uno dibuja su trazada en secreto pasándose el móvil; luego corréis todos a la vez, cada uno con su tubo de turbo en una esquina de la pantalla. Puntos y victorias entre carreras.
* Pensado para pantalla cuadrada (Unihertz Titan 2, 1440x1440) y su teclado físico, pero funciona en cualquier móvil Android 7.0 o superior.

## Controles

| | Táctil | Teclado (Titan 2) |
|---|---|---|
| Menú | tocar | 1 Jugar · 2 Local · 3 Garaje · 4 Ajustes |
| Dibujar | arrastrar desde tu coche | Retroceso o C = borrar · Enter/Espacio = ¡Correr! |
| Turbo (1 jugador) | mantener pulsado | Espacio, Enter o T |
| Turbo (local) | tocar tu tubo | J1 = Q · J2 = P · J3 = Z · J4 = M |

## Cómo conseguir el APK (sin instalar nada, solo con el navegador)

1. Entra en <https://github.com> (cuenta gratuita) y crea un repositorio nuevo: **New repository**, nombre `trazo-gp`, **Create repository**.
2. En el repositorio pulsa **uploading an existing file** (o *Add file → Upload files*) y sube el archivo `TrazoGP-proyecto.zip` **sin descomprimir**. Pulsa **Commit changes**.
3. *Add file → Create new file*. En el nombre escribe exactamente `.github/workflows/build.yml` (al escribir `/` se crean las carpetas). Pega dentro el contenido del archivo `build.yml` que te di aparte. Pulsa **Commit changes**.
4. Abre la pestaña **Actions**: verás "Compilar APK" en marcha (3 a 6 minutos). Cuando termine con un ✓ verde, ya está.
5. Vuelve a la pestaña **Code**, a la derecha abre **Releases**, entra en la última y descarga `TrazoGP.apk` (en *Assets*).
6. Ábrelo en el móvil. Android pedirá permiso para "instalar apps desconocidas" para el navegador o el gestor de archivos; actívalo. Si Google Play Protect avisa, elige **Instalar de todos modos**.

Si tienes ordenador, también vale descomprimir el ZIP y subir la carpeta entera (incluida `.github`).

## Si la compilación falla

Abre **Actions**, entra en la ejecución con ❌, abre el paso marcado en rojo y hazme una captura (o copia el texto en rojo). Con eso lo corrijo. El proyecto compila primero "a mano" con las herramientas del SDK (`tools/build_apk.sh`) y, si eso falla, lo intenta con Gradle como plan B.

Si el juego se abre pero aparece texto rojo abajo en la pantalla, hazme una captura también.

## Notas

* La clave de firma (`keystore/trazogp.jks`, contraseña `trazogp123`) va incluida a propósito para que las versiones nuevas se instalen encima de las antiguas y conserves el progreso. Si el repositorio es público, cualquiera puede ver esa clave; para un juego personal no importa. Si la borras, se generará otra en cada compilación y tendrás que desinstalar el juego antes de instalar una versión nueva.
* El progreso (monedas, estrellas, coches) se guarda en el móvil. Ajustes → Borrar progreso lo reinicia.
* No se usa ningún permiso de Android ni internet.


## Novedades 1.1

- 35 circuitos (20 muy rápidos, marcados con ⚡) en 4 ambientes: hierba, desierto, nieve y noche.
- 12 coches distintos (3 familias de carrocería). En el modo local todo está desbloqueado y cada jugador elige su coche y puede poner su nombre.
- Reglas extra opcionales: rebufo, franjas de impulso y charcos de aceite, salida lanzada y lluvia.
- Cámara cenital que se acerca y sigue la acción (se puede apagar en Ajustes).
- Texturas nuevas: suelo, asfalto, gravilla, pianos, muros con sombra, gradas, farolas y faros de noche.
