<div align="center">

<img src="docs/images/wikar-radio-logo.png" alt="Wikar Radio" width="160" />

# W-Radio

**Android Internet Radio Player**

*Слушай радио со всего мира.*

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Media3](https://img.shields.io/badge/Media3-ExoPlayer-19BDEB)
![Room](https://img.shields.io/badge/Room-2.6-071525)
![License](https://img.shields.io/badge/License-MIT-yellow)
![GitHub](https://img.shields.io/badge/GitHub-Wikaar%2FOnline--radio--1.0-181717?logo=github)

[English version](README.en.md) · [План развития](docs/ROADMAP.md) · [Releases](https://github.com/Wikaar/Online-radio-1.0/releases)

</div>

---

## 📡 О проекте

**Wikar Radio** — Android-плеер для интернет-радио. Он простой, быстрый и функциональный: удобный поиск, стабильное воспроизведение в фоне и много настроек внешнего вида.

## ⚙️ Возможности

- ✅ Каталог из тысяч радиостанций ([Radio Browser](https://www.radio-browser.info/)): Мир → континент → страна → регион и жанр
- ✅ Поиск по названию и жанру с историей, быстрыми жанрами и подгрузкой результатов
- ✅ Избранное со своим порядком (перетаскивание) и «Недавно слушали»
- ✅ Честные статусы плеера, автопереподключение при обрыве сети, переключение станций
- ✅ Восстановление последней станции, автозапуск по желанию, таймер сна
- ✅ Фоновое воспроизведение и управление из уведомления
- ✅ Android Auto: избранное, недавние, популярные, страны, голосовой поиск
- ✅ Виджет на рабочий стол: продолжает последнюю станцию
- ✅ Темы: светлая / тёмная / системная, встроенные обои и своё изображение
- ✅ Язык: системный, русский, Deutsch, English
- ✅ HTTPS в приоритете, поддержка HLS, проверка доступности потока
- ✅ Название текущего трека в плеере, шторке, Android Auto и виджете
- ✅ Эквалайзер с пресетами
- ✅ Экспорт и импорт избранного в файл

## 🖼️ Скриншоты

Скриншоты работающего приложения появятся здесь после съёмки на устройстве.

## 🧩 Технологии

- **Kotlin**
- **Jetpack Compose** (Material 3)
- **Android Media3** (ExoPlayer)
- **Room Database**
- **Radio Browser API**
- **Coil** (загрузка изображений)
- **Android Auto** (MediaLibraryService)
- **Widget** (виджет рабочего стола)

## ⬇️ Установка

1. Перейди в раздел [Releases](https://github.com/Wikaar/Online-radio-1.0/releases) (или во вкладку [Actions](https://github.com/Wikaar/Online-radio-1.0/actions): там артефакт `wikar-radio-debug` из последней успешной сборки).
2. Скачай последнюю версию APK.
3. Установи приложение на Android 8.0+. Начиная с версии 1.1.3 обновления ставятся поверх старой версии.

### Сборка из исходников

Нужны JDK 17 и Gradle 8.9 (Gradle Wrapper в репозитории нет):

```bash
gradle :app:assembleDebug
```

Готовый APK: `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions собирает его автоматически при каждом push в `main` и для pull request.

## 🚀 Планы развития

- [ ] Название текущего трека (ICY-метаданные) в плеере и виджете
- [ ] Эквалайзер и настройки звука
- [ ] Синхронизация избранного (опционально)

Подробнее — в [docs/ROADMAP.md](docs/ROADMAP.md).

## ⚖️ Лицензия

Проект распространяется под лицензией [MIT](LICENSE): его можно свободно использовать, изменять и распространять, в том числе в коммерческих целях, при условии **упоминания автора** — сохранения строки `Copyright (c) 2026 Wikaar` и текста лицензии во всех копиях.

## 🔗 Ссылки

- Репозиторий: [github.com/Wikaar/Online-radio-1.0](https://github.com/Wikaar/Online-radio-1.0)
- Релизы: [github.com/Wikaar/Online-radio-1.0/releases](https://github.com/Wikaar/Online-radio-1.0/releases)
