package org.lokey.app

object Native {
    // What -march=armv8.2-a+dotprod+fp16 lets the compiler use. One missing instruction would crash the app.
    private val fast=listOf("asimddp","asimdhp","fphp","atomics","asimdrdm","crc32")
    init {
        val library=if(dotprod(try { java.io.File("/proc/cpuinfo").readText() } catch(_:java.io.IOException) { "" })) "lokey-dotprod" else "lokey"
        val loaded=try { System.loadLibrary(library);library } catch(error:UnsatisfiedLinkError) {
            if(library=="lokey") throw error
            System.loadLibrary("lokey");"lokey"
        }
        android.util.Log.i("Lokey","Native library: $loaded")
    }
    internal fun dotprod(cpuinfo:String):Boolean {
        val cores=cpuinfo.lines().filter { it.startsWith("Features") }.map { it.substringAfter(':').trim().split(' ') }
        return cores.isNotEmpty() && cores.all { it.containsAll(fast) }
    }
    external fun npuAvailable():Boolean
    external fun beginModelUse(kind:Int)
    external fun endModelUse(kind:Int)
    external fun touchModel(kind:Int)
    external fun modelGeneration(kind:Int):Long
    external fun modelIdleMillis(kind:Int):Long
    external fun modelUsers(kind:Int):Int
    external fun residentModels():Int
    external fun nextModelIdleMillis(idleMillis:Long):Long
    external fun trimModels(idleMillis:Long):Int
    private fun modelChanged() { ModelMemory.changed() }
    external fun loadText(path: String,accelerator:Int=0): Boolean
    external fun textBackend():String
    external fun resetText()
    external fun predict(text: String): String
    external fun rank(context: String, language: String, words: Array<String>): FloatArray
    // Called while the search runs: the best words once they are final, then again with a phrase if there is one.
    fun interface Words { fun words(value:String,phrase:String) }
    external fun complete(context:String,language:String,prefix:String,edits:Int=0,phraseWords:Int=0,first:Words?=null):String
    external fun cancelText()
    external fun score(context:String,language:String,words:Array<String>):FloatArray
    external fun letters(): FloatArray
    external fun loadSpeech(path: String,projector:String="",accelerator:Int=0): Boolean
    external fun repackQwen(source:String,decoder:String,encoder:String):Boolean
    external fun speechBackend():String
    external fun transcribe(samples:FloatArray,language:String=""):String
    external fun cancelSpeech()
    external fun loadTranslator(path:String):Boolean
    external fun translate(request:String,epoch:Long,sink:Translation.Sink):String
    external fun cancelTranslation():Long
    external fun closeTranslator()
    external fun unloadModel(path:String,voice:Boolean)
    external fun release()
}
