# SistemaTSP v0.6.1 — La Última Neurona

## Dirección visual
Se consolidó una apariencia azul y negra para el proyecto académico La Última Neurona.

| Uso | Color |
|---|---|
| Fondo principal | `#030714` |
| Paneles | `#080F23` |
| Azul intenso de referencia | `#000675` |
| Botón y navegación | `#2176FF` |
| Cian / nodos y gráfica | `#00DFFF` |
| Ruta ACO | `#4A9FFF` |
| Ciudad inicial | `#FFCA55` |
| Éxito | `#78DFC1` |
| Texto | `#EDF5FF` |

## Cambios reales
- Encabezado con degradado negro / azul intenso, versión visible `v0.6.1`.
- Botones Iniciar y Guardar con tonos de azul coherentes; sin degradado morado ni bordes verde fosforescente.
- Navegación activa, campos, tarjetas de métricas, panel de convergencia, scroll y modo de análisis armonizados.
- Mapa JavaFX: ruta azul cielo, ciudades cian y ciudad inicial ámbar; cuadrícula más tenue. No cambia la proyección XY ni los índices.
- Gráfica de convergencia: línea cian, marcas de mejora azules y ejes de alto contraste.
- Se conserva panel avanzado desplegable, mapa autoajustado, zoom/pan, modo exposición, origen aleatorio y exportación.

## Alcance técnico
Sin cambios en `algoritmo`, `datos`, `experimentos`, `modelo`, `servicio` o `exportacion`. Los cambios de código de interfaz se limitan a pintura, etiquetas y versión; `pom.xml` cambia únicamente versión Maven. No se añadieron dependencias.

## Ajuste de identidad para la entrega
- El título de la ventana y la cabecera identifican al proyecto como `SistemaTSP — La Última Neurona`.
- La ventana de información del proyecto utiliza el mismo nombre de equipo.
- Se retiraron los nombres comerciales de paleta del README, comentarios CSS y notas de versión.
- La apariencia azul, la lógica ACO, los datasets, las exportaciones y las pruebas permanecen intactos.
