package com.zerocore.linux.engine

object AnsiText {
    private val ANSI_REGEX = Regex("\u001B\\[[0-9;?]*[ -/]*[@-~]|\u001B\\][^\u0007]*\u0007|\u001B[()][0-9A-B]")

    fun strip(input: String): String = ANSI_REGEX.replace(input, "")
}
