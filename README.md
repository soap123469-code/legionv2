# The Legion (Forge 1.20.1) - Etapa 2a

Ejercitos, castillos e invasiones.

## Reclutar
Clic derecho a un **aldeano** con una espada (o cualquier arma, incluidas las de otros mods) o un **arco** en la mano: se une a la
Legion y el arma pasa a ser suya. Los aldeanos bebe no se pueden reclutar. Para comerciar con un aldeano, ten otra cosa en la mano.
- Con un **arco** sale **arquero**. Con un arma cuerpo a cuerpo sale **caballero** o **lancero** (al azar).
- Si el aldeano ya tenia nombre, lo conserva. Conserva siempre el mismo aspecto.
- Para pruebas: /give @s thelegion:legionnaire_spawn_egg (sin dueño; la clase sale al azar y el primero que le haga clic es su dueño).

## Clases
- **Caballero:** 40 de vida, resistente al empuje, escudo si no lleva otro objeto en la mano secundaria.
- **Arquero:** 24 de vida, dispara flechas (hasta 20 bloques) y retrocede si el enemigo se acerca.
- **Lancero:** 32 de vida, golpea desde mas lejos que los demas.

## Equipar
Clic derecho sobre el legionario con un arma, escudo o pieza de armadura: se la pone y te devuelve lo que llevaba.
Funciona con cualquier armadura (cuero, hierro, diamante, netherita, de otros mods...) y con armas de otros mods.

## Ordenes
Agachado + clic derecho con la mano vacia: cambia entre Seguir, Mantener posicion y Guardia.
Clic derecho con la mano vacia: muestra clase, orden y vida.

## Skins (Minecraft Comes Alive)
Si MCA esta instalado, cada legionario recibe una skin armada en memoria con las capas de MCA: piel clasica + cara + ropa segun la clase
(arquero = ropa de arquero; caballero = guardia o armero; lancero = guardia o herrero de armas) + pelo. No se copia ningun archivo de MCA.
Los aldeanos reclutados conservan siempre el mismo aspecto. Sin MCA se usan 4 skins originales.
Config: config/thelegion-client.toml (useMcaSkins, skinTextures). Los aldeanos de MCA tambien se pueden reclutar (son aldeanos normales por dentro).

## Mejora de aldeas
Cuando te acercas a una aldea de Minecraft (llanura, desierto, sabana, nieve, taiga), el mod la analiza UNA vez: busca la salida de cada
puerta, agrupa las zonas por las que se puede caminar y, si hay zonas con casas separadas (agua, barrancos, desniveles), las une con un camino
de 2 bloques de ancho: pendientes de 1 bloque por celda, puentes con barandas sobre huecos y agua (con pilares), y farolillos.
Material segun la aldea (roble, arenisca, acacia, abeto). Construye de a poco (placementsPerTick en config/thelegion-common.toml).
- /legion improve (operadores): analiza la aldea cercana aunque ya se haya hecho (para probar). Dice cuantas conexiones tendio.
- Probar: crea un mundo creativo y usa /locate structure minecraft:village_plains (o desert, savanna, snowy, taiga).
- Limites: rutas de hasta 90 celdas, en "L", sin atravesar edificios; si no hay un trazado libre o es demasiado empinado, esa conexion se omite.

## Fortalezas de saqueadores
Cada puesto de saqueadores (pillager outpost) que encuentres se rodea UNA vez con una fortaleza: muralla de 29x29 con almenas, 4 torres
en las esquinas, puerta, patio con fogata, armeria con 2 cofres de botin de saqueadores, barracas y una guarnicion
(fortressGarrison = 14 por defecto: 14 pillagers, 4 vindicators, 1 evoker y 1 ravager; los primeros 4 arqueros van en las torres).
La torre original queda en el centro. Los saqueadores de la guarnicion no se alejan de la fortaleza.
- /legion fortress (operadores): fortifica el puesto cercano o, si no hay ninguno, construye una fortaleza delante de ti (para probar).
- Los saqueadores tambien atacan a tus legionarios, y los legionarios a ellos.

## Invasiones por oleadas
Cada 30-45 minutos reales (invasionMinMinutes / invasionMaxMinutes) y si tienes al menos 1 soldado propio a menos de 80 bloques
(invasionMinSoldiers), suena una campana y un ejercito de saqueadores marcha hacia donde estas. Hay 5 oleadas (invasionWaves), con barra de jefe:
- Oleada 1: 6 pillagers + 3 vindicators. Cada oleada suma mas; desde la 3 hay evokers y desde la 4 ravagers; la ultima trae un capitan (80 de vida).
- El tamaño crece con tu ejercito: +10% por soldado (hasta +200%), y se multiplica por invasionScale.
- Cada oleada termina cuando queda el 20% con vida (o a los 3 minutos); hay 10 s de respiro entre oleadas.
- Ganar: efecto Heroe de la Aldea (2 dias), esmeraldas y experiencia. Si mueres o te alejas mas de 160 bloques, la invasion termina. Maximo 15 minutos.
- /legion invasion (operadores): empieza una ahora mismo para probar.

## Epic Fight
Opcional. El parche de Epic Fight para los legionarios se agrega mas adelante, cuando se pruebe con tu version.
