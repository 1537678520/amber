package dev.amber.control.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 命令流水账。App 里每一次特权调用都会留痕，既是调试工具，也是"我到底改了什么"的凭据。
 */
object OpLog {

    data class Entry(
        val id: Long,
        val time: Long,
        val cmd: String,
        val code: Int,
        val output: String,
        val ms: Long,
    ) {
        val ok: Boolean get() = code == 0
    }

    private val _list = MutableStateFlow<List<Entry>>(emptyList())
    val list: StateFlow<List<Entry>> = _list.asStateFlow()

    private var seq = 0L

    fun record(r: CmdResult, ms: Long) {
        val e = Entry(++seq, System.currentTimeMillis(), r.cmd, r.code, r.output, ms)
        _list.value = (listOf(e) + _list.value).take(300)
    }

    fun clear() {
        _list.value = emptyList()
    }

    fun count(): Int = _list.value.size
}
