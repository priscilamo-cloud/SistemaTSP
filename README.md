# SistemaTSP — La Última Neurona

**Versión 0.6.1**  
**Equipo:** La Última Neurona  
**Java:** 21 · **GUI:** JavaFX 21 · **Gestor:** Maven · **Pruebas:** JUnit 5

Sistema de escritorio académico que resuelve el Problema del Viajero (TSP) usando Ant System (ACO) programado desde cero. Datos XY: WG59, USCAP y SGB128. Incluye selección de ciudad inicial manual o aleatoria, cancelación, mapa interactivo XY, historial de convergencia y exportación de cuatro evidencias por ejecución: `reporte_tsp.txt`, `convergencia.csv`, `ruta.png`, `convergencia.png`.

## Abrir en IntelliJ IDEA

1. Extrae el ZIP completo, **sin** mezclarlo con versiones anteriores. Conservar la versión previa como respaldo.
2. Abre la carpeta `SistemaTSP` que contiene `pom.xml` y el directorio `datos/`.
3. Confirma que tanto el SDK del proyecto como Maven Runner usan **JDK 21**.
4. En Maven ejecuta **Lifecycle → clean**, luego **Lifecycle → test**.
5. Después ejecuta **Plugins → javafx → javafx:run**.
6. El directorio de trabajo debe ser `SistemaTSP/`: desde él se resuelve la carpeta `datos/`.

No se requiere instalar librerías manualmente: Maven se encarga de las dependencias declaradas en `pom.xml` cuando existe acceso a repositorios.

## Interfaz gráfica

- Fondo negro medianoche y tonos azules, controles azul eléctrico y cian; ruta azul cielo, ciudades cian, origen ámbar y estado completado verde menta.
- Mapa que se encuadra automáticamente cuando se inicia/finaliza una nueva ejecución, con zoom/pan manuales disponibles después.
- Parámetros avanzados en panel desplegable; controles Iniciar/Detener fijos.
- Tarjetas científicas: mejor distancia, diferencia porcentual frente a vecino más cercano, tiempo, iteraciones, origen y estado.
- Convergencia con más espacio y ventana Análisis, modo Exposición y exportación accesible.

## Interpretación correcta

- La distancia es **euclidiana en unidades XY**, no kilómetros.
- La variación **positiva** contra vecino más cercano indica que ACO encuentra menor costo; la negativa significa que el costo ACO es mayor. No es una garantía de optimalidad.
- La semilla sigue controlando la reproducibilidad de ACO; la selección aleatoria de origen desde la GUI usa una fuente independiente.
- La calidad puede variar según parámetros y semilla; ACO no garantiza el óptimo global.

## Pruebas y documentación

Consulta `CAMBIOS_v061_IDENTIDAD.md` y `VALIDACION_v061.md`. El núcleo fue ejecutado con JDK 21; la compilación Maven y apertura visual JavaFX deben comprobarse en Windows/IntelliJ. El ZIP entrega **solo código fuente, recursos, datasets, pruebas, pom.xml y documentos**; no contiene ejecutables, scripts o archivos de resultados.

Los orígenes de datos están documentados en `LICENSES/ORIGEN_DATOS.md`.
