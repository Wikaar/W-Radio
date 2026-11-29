<div align="center">

<img src="docs/images/w-radio-logo.png" alt="W Radio" width="260" />

# W Radio

**Android Internet Radio Player**

*Слушай радио со всего мира.*

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Media3](https://img.shields.io/badge/Media3-ExoPlayer-19BDEB)
![Room](https://img.shields.io/badge/Room-2.6-071525)
![License](https://img.shields.io/badge/License-MIT-yellow)
![GitHub](https://img.shields.io/badge/GitHub-Wikaar%2FOnline--radio--1.0-181717?logo=github)

<a href="https://github.com/Wikaar/Online-radio-1.0/releases/latest"><img src="https://img.shields.io/badge/⬇_Скачать_APK-v1.5.7-FF7A00?style=for-the-badge&labelColor=1A1A1F" alt="Скачать APK" /></a>

[English version](README.en.md) · [План развития](docs/ROADMAP.md) · [Releases](https://github.com/Wikaar/Online-radio-1.0/releases)

<br />

<img src="docs/screenshots/banner-ru.png" alt="W Radio — регионы, плеер, избранное" width="100%" />

</div>

---

## 📡 О проекте

**W Radio** — Android-плеер для интернет-радио. Он простой, быстрый и функциональный: удобный поиск, стабильное воспроизведение в фоне и много настроек внешнего вида.

## ⚙️ Возможности

| | Что умеет |
|:-:|---|
| 🌍 | **Тысячи станций** из [Radio Browser](https://www.radio-browser.info/): Мир → континент → страна → регион и жанр |
| 🔎 | **Поиск** по названию и жанру — с историей, быстрыми жанрами и подгрузкой результатов |
| ❤️ | **Избранное** со своим порядком (перетаскивание) и «Недавно слушали», экспорт и импорт в файл |
| 📶 | **Надёжный плеер**: честные статусы, автопереподключение при обрыве сети, переключение станций |
| 🎵 | **Название трека** в плеере, шторке, Android Auto и виджете |
| 🌙 | **Таймер сна**, восстановление последней станции, автозапуск по желанию |
| 🔔 | **Фоновое воспроизведение** и управление из уведомления |
| 🚗 | **Android Auto**: избранное, недавние, популярные, жанры, страны, голосовой поиск, кнопка «в избранное» |
| 🧩 | **Виджет** на рабочий стол — продолжает последнюю станцию |
| 🎚️ | **Эквалайзер** с пресетами: Flat, Bass boost, Rock, Pop, Voice, Jazz, Classical |
| 🎨 | **Темы** светлая / тёмная / системная, встроенные обои или своё фото |
| 🌐 | **Язык**: системный, русский, Deutsch, English |
| 🔒 | **HTTPS в приоритете**, поддержка HLS, проверка доступности потока |

## 🖼️ Скриншоты

<div align="center">
<table>
  <tr>
    <td align="center"><img src="docs/screenshots/ru-player.png" width="200" alt="Плеер" /><br /><sub><b>Плеер</b></sub></td>
    <td align="center"><img src="docs/screenshots/ru-regions.png" width="200" alt="Регионы мира" /><br /><sub><b>Регионы мира</b></sub></td>
    <td align="center"><img src="docs/screenshots/ru-favorites.png" width="200" alt="Избранное" /><br /><sub><b>Избранное</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/ru-drawer.png" width="200" alt="Меню" /><br /><sub><b>Меню</b></sub></td>
    <td align="center"><img src="docs/screenshots/en-equalizer.png" width="200" alt="Эквалайзер (EN)" /><br /><sub><b>Эквалайзер (EN)</b></sub></td>
    <td align="center"><img src="docs/screenshots/en-wallpaper.png" width="200" alt="Обои (EN)" /><br /><sub><b>Обои (EN)</b></sub></td>
  </tr>
</table>
</div>

> Интерфейс переключается между русским, немецким и английским прямо в настройках — английские скриншоты в [README.en.md](README.en.md).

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

1. Перейди в раздел [Releases](https://github.com/Wikaar/Online-radio-1.0/releases) (или во вкладку [Actions](https://github.com/Wikaar/Online-radio-1.0/actions): там артефакт `wikar-radio` с APK из последней успешной сборки).
2. Скачай последнюю версию APK.
3. Установи приложение на Android 8.0+. Начиная с версии 1.1.3 обновления ставятся поверх старой версии.

### Сборка из исходников

Нужны JDK 17 и Gradle 8.9 (Gradle Wrapper в репозитории нет):

```bash
gradle :app:assembleDebug
```

Готовый APK: `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions собирает его автоматически при каждом push в `main` и для pull request.

## 🚀 Планы развития

- [ ] Статистика прослушивания
- [ ] Синхронизация избранного (опционально)

Подробнее — в [docs/ROADMAP.md](docs/ROADMAP.md).

## ⚖️ Лицензия

Проект распространяется под лицензией [MIT](LICENSE): его можно свободно использовать, изменять и распространять, в том числе в коммерческих целях, при условии **упоминания автора** — сохранения строки `Copyright (c) 2026 Wikaar` и текста лицензии во всех копиях.

## 🔗 Ссылки

- Репозиторий: [github.com/Wikaar/Online-radio-1.0](https://github.com/Wikaar/Online-radio-1.0)
- Релизы: [github.com/Wikaar/Online-radio-1.0/releases](https://github.com/Wikaar/Online-radio-1.0/releases)

---

<div align="center">

<sub>Сделано с 🧡 — <a href="https://github.com/Wikaar">Wikaar</a> · 2026</sub>

</div>
