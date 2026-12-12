package io.github.deskezz_exe.videostudio.linux

/** Renders two seconds of simple animation, for developers. The output is not translated. */
class RenderTest(private val environment: LinuxEnvironment, private val log: (String) -> Unit) {

    suspend fun run(): Boolean {
        MODES.forEach { mode ->
            log("== hyperframes render $mode")
            val started = System.nanoTime()
            val code = environment.run(script(mode)) { if (!it.startsWith("@hf-") && '█' !in it) log(it) }
            log("exit code $code, ${(System.nanoTime() - started) / 1_000_000} ms")
            if (code == 0) return true
        }
        return false
    }

    private companion object {
        /** What HyperFrames chooses for the device first, then the most modest settings. */
        val MODES = listOf("", "--workers 1 --low-memory-mode")

        fun script(mode: String) = """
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
            hyperframes render $mode --quality draft --output out.mp4
            ffprobe -v error -show_entries stream=codec_name,width,height,nb_frames -of default=nw=1 out.mp4
        """.trimIndent()
    }
}
