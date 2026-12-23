# Fingerprint Shield WebExtension

Это расширение инжектится в GeckoView через `runtime.webExtensionController`.
Оно подменяет отпечаток на `document_start` каждого фрейма.

## Как подключить

В `MainActivity.kt` раскомментируйте установку расширения:

```kotlin
val extUrl = "resource://android/assets/extension/"
runtime.webExtensionController.install(extUrl).accept(
    { extension -> /* installed */ },
    { error -> /* handle */ }
)
