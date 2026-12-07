package io.github.stivengjekaj.inlay.editor

/** Ready shapes for a path layer, as SVG path data in a 100 by 100 box. */
object PathPresets {
    val all: List<Pair<String, String>> = listOf(
        "Star" to "M50,5 L61,38 L95,38 L67,59 L78,92 L50,72 L22,92 L33,59 L5,38 L39,38 Z",
        "Heart" to "M50,88 C20,66 5,48 5,30 C5,15 17,5 30,5 C40,5 47,11 50,18 C53,11 60,5 70,5 C83,5 95,15 95,30 C95,48 80,66 50,88 Z",
        "Wave" to "M0,60 C15,40 35,40 50,60 C65,80 85,80 100,60 L100,100 L0,100 Z",
        "Blob" to "M52,6 C74,6 94,22 94,46 C94,70 80,94 54,94 C28,94 6,78 6,52 C6,26 30,6 52,6 Z",
        "Arrow" to "M5,40 L60,40 L60,20 L95,50 L60,80 L60,60 L5,60 Z",
        "Ring" to "M50,5 A45,45 0 1,1 49.99,5 Z M50,25 A25,25 0 1,0 50.01,25 Z",
        "Tab" to "M0,100 L0,30 C0,13 13,0 30,0 L70,0 C87,0 100,13 100,30 L100,100 Z"
    )
}
