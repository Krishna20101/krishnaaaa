plugins {
    id("com.android.application") apply false
    id("dev.flutter.flutter-gradle-plugin") apply false
}

// App modules built-in Kotlin (Flutter) ka stdlib version kuchh AndroidX
// artifacts ke cached metadata se mismatch ho gaya tha; yahan ek stable
// version pin kar dete hain taaki debugRuntimeClasspath reliably resolve ho.
subprojects {
    configurations.all {
        resolutionStrategy {
            force("org.jetbrains.kotlin:kotlin-stdlib:2.1.20")
            force("org.jetbrains.kotlin:kotlin-stdlib-jdk7:2.1.20")
            force("org.jetbrains.kotlin:kotlin-stdlib-jdk8:2.1.20")
        }
    }
}
