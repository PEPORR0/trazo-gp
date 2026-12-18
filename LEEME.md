# Trazo GP

Juego de carreras de "dibujar la trazada" para Android, original (nombre, circuitos, coches y gráficos propios; no usa nada de DrawRace 2).

* Dibujas con el dedo UNA vuelta completa y tu coche la sigue; cuanto más suave la trazada, más rápido va.
* 35 circuitos (más de 15 muy rápidos), garaje con mejoras de coche y monedas.
* **12 coches en 6 rangos** (Común, Poco común, Raro, Épico, Legendario, Mítico), cada uno con su habilidad especial y un bono de rango; cuanto más alto el rango, más fuerte. Los coches con rango alto llevan aura y estela de colores.
* Estilo de dibujo animado: coches con contorno grueso y ojos, menús con fondo de patrón y botones de gominola.
* **Gráficos v1.4**: carreteras de tierra/arena/nieve/asfalto con rodadas y marcas de neumáticos, césped y suelo con textura, vallas de madera, muros de piedra o hielo, árboles, palmeras, cactus y rocas con sombras largas y suaves, banderines, polvo al derrapar y un icono nuevo (coche-personaje sobre un fondo de rayos).
* Modo local con tiempo límite para dibujar (20 s, 30 s, 45 s o sin límite): si se acaba, el piloto automático termina tu vuelta (un poco más lenta).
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

## Créditos

* Texturas, árboles, rocas, icono y mascota: dibujados por código para este juego (`tools/make_art.py` y `tools/make_icon.py`); son originales.
* Tipografía **Lilita One**, de Juan Montoreano, con licencia SIL Open Font License 1.1 (texto en `app/src/main/assets/fonts/OFL.txt`).
