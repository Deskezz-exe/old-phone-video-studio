package io.github.deskezz_exe.videostudio.linux

import java.util.Locale

/**
 * Renders two seconds of simple animation in each mode and compares the times, for developers.
 * The output is not translated.
 */
class RenderTest(private val environment: LinuxEnvironment, private val log: (String) -> Unit) {

    /** Returns true if at least one mode worked. */
    suspend fun run(): Boolean {
        val results = MODES.map { (name, options) ->
            log("== $name")
            val started = System.nanoTime()
            val code = environment.run(script(options)) { if (!it.startsWith("@hf-") && '█' !in it) log(it) }
            val seconds = (System.nanoTime() - started) / 1_000_000_000.0
            Triple(name, code, seconds)
        }
        log("== Summary")
        results.forEach { (name, code, seconds) ->
            log("%-22s %s, %.1f s".format(Locale.ROOT, name, if (code == 0) "ok" else "FAILED ($code)", seconds))
        }
        return results.any { (_, code, _) -> code == 0 }
    }

    private companion object {
        /** HyperFrames picks the first one by itself on devices with 8 GB of memory or less. */
        val MODES = listOf(
            "low memory" to "--workers 1 --low-memory-mode",
            "fast capture" to "--workers 1 --no-low-memory-mode",
            "fast, 2 workers" to "--workers 2 --no-low-memory-mode",
        )

        fun script(options: String) = """
            set -e
            rm -rf /tmp/render-test && mkdir -p /tmp/render-test && cd /tmp/render-test
            cat > index.html <<'HTML'
            <!doctype html>
            <html lang="en">
            <head><meta charset="utf-8"><title>Render test</title><style>
            body { margin: 0; background: #171717; }
            #root { position: relative; width: 1080px; height: 1920px; overflow: hidden; background: #171717; }
            #title { position: absolute; left: 90px; top: 800px; color: #f5741c; font: 700 120px "Noto Sans"; }
            </style></head>
            <body>
            <div id="root" data-composition-id="main" data-start="0" data-duration="2" data-width="1080" data-height="1920">
            <div id="title" class="clip" data-start="0" data-duration="2" data-track-index="0">Проверка ✅</div>
            </div>
            <script>window.__timelines = window.__timelines || {};</script>
            </body></html>
            HTML
            hyperframes render $options --quality draft --output out.mp4
            ffprobe -v error -show_entries stream=codec_name,width,height,nb_frames -of default=nw=1 out.mp4
        """.trimIndent()
    }
}
