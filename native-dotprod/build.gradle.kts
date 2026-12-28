// Builds the app's native library again for CPUs with dot product instructions, as liblokey-dotprod.so.
// Native.kt loads it only where /proc/cpuinfo lists every instruction it may use.
plugins { id("com.android.library") }
android {
    namespace="org.lokey.dotprod"
    compileSdk=37
    ndkVersion="28.2.13676358"
    providers.gradleProperty("lokeyNdkPath").orNull?.let { ndkPath=it }
    defaultConfig {
        minSdk=28
        ndk { abiFilters += "arm64-v8a" }
        externalNativeBuild { cmake {
            arguments += listOf("-DANDROID_STL=c++_static","-DCMAKE_BUILD_TYPE=Release",
                "-DCMAKE_JOB_POOLS=compile=4","-DCMAKE_JOB_POOL_COMPILE=compile",
                "-DGGML_CPU_ARM_ARCH=armv8.2-a+dotprod+fp16","-DLOKEY_OUTPUT_NAME=lokey-dotprod")
            providers.gradleProperty("lokeyRuntimeRoot").orNull?.let { arguments += "-DLOKEY_RUNTIME_ROOT=$it" }
            targets += "lokey"
        } }
    }
    externalNativeBuild { cmake { path=file("../app/src/main/c/CMakeLists.txt");version="3.31.6" } }
}
