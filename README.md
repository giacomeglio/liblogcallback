JNI Log callback
=====

A tiny Android library to display the contents of the Logcat log on the screen using this JNI callback [function](https://developer.android.com/ndk/reference/group/logging#group___logging_1ga0e29961fa7bd5904bfc142d795af1fd6).

### Abstract

This library will let you display your log messages as an overlay on top of your UI.

Extremely useful for testers and users, who can report any anomalies by exporting the logs.

### How to download and Install

Add the following to your `settings.gradle.kts` and `build.gradle.kts` files:

```kotlin
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}
```

```kotlin
android {
    compileSdk = 36 // 30 or later
}

dependencies {
    implementation("com.github.giacomeglio:liblogcallback:v1.1")
}
```

Another option is to simply clone this repo and import it into Android Studio as a module.

### Code Example

```xml
<manifest>
    <uses-sdk tools:overrideLibrary="com.github.giacomeglio.liblogcallback" />
</manifest>
```

```kotlin
class MyApplication : Application() {

    override fun onCreate() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val singleton = LogSingleton.getInstance()
            singleton.initialize(applicationContext, true, 3)
            singleton.setMinimumPriority('I')
            singleton.startLogger()
        }
        super.onCreate()
    }
}
```

```kotlin
class MainActivity : AppCompatActivity() {

    override fun onPrepareOptionsMenu(menu: Menu?): Boolean {
        val menuitem = menu?.findItem(R.id.action_log)
        menuitem?.let {
            menuitem.isVisible = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        }
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_log -> {
                val intent = Intent(this, LogActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_DOCUMENT
                startActivity(intent)
                true
            }

            else -> super.onOptionsItemSelected(item)
        }
    }
}
```

### Contact Us

If you like my project and think it would be useful for your business, please feel free to contact me via Gmail using the same GitHub username.
