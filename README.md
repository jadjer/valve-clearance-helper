<div align="center">
  <img src="https://googleusercontent.com" alt="Valve Clearance Helper Logo" width="120" height="120" />

  <h1>Valve Clearance Helper</h1>

  <p>
    <strong>Мобильный помощник и калькулятор регулировочных шайб для настройки тепловых зазоров клапанов двигателя</strong>
  </p>

  <p>
    <a href="https://play.google.com/store/apps/details?id=by.jadjer.valveclearance">
      <img src="https://shields.io" alt="Google Play" />
    </a>
    <img src="https://shields.io" alt="Android" />
    <img src="https://shields.io" alt="Kotlin" />
  </p>
</div>

---

## 📖 О проекте

**Valve Clearance Helper** — это Android-приложение, созданное для упрощения регулировки тепловых зазоров клапанов ДВС (с использованием регулировочных шайб или толкателей). Приложение автоматически рассчитывает необходимые номиналы и подсказывает, какие из имеющихся шайб можно переставить между клапанами, а какие требуется заменить на новые, чтобы минимизировать затраты.

### ✨ Основные возможности

* **🧮 Умный подбор шайб:** автоматический расчет оптимальной перестановки уже установленных шайб и определение номиналов для покупки.
* **📏 Учет замеров:** удобный ввод измеренных зазоров, текущих толщин шайб и целевых допусков производителя, а также управление сохраненными замерами.
* **🛠 Снижение затрат на обслуживание:** минимизация количества новых шайб за счет грамотного перераспределения имеющихся.
* **🔒 Полная приватность:** все расчеты выполняются локально на устройстве, приложение не собирает и не передает пользовательские данные третьим лицам.

---

## 📸 Скриншоты

<p align="center">
  <img src="https://googleusercontent.com" width="23%" alt="Screenshot 1" />
  <img src="https://googleusercontent.com" width="23%" alt="Screenshot 2" />
  <img src="https://googleusercontent.com" width="23%" alt="Screenshot 3" />
  <img src="https://googleusercontent.com" width="23%" alt="Screenshot 4" />
</p>

---

## 🏗 Архитектура проекта

Проект построен по модульному принципу с использованием Gradle Kotlin DSL (`*.gradle.kts`):

```text
valve-clearance-helper/
├── app/              # Пользовательский интерфейс, экраны ввода замеров и навигация
├── shim-calculator/  # Независимый модуль с алгоритмом расчета и оптимизации перестановки шайб
└── gradle/           # Конфигурация зависимостей (Version Catalog)
```

---

## 🚀 Сборка и запуск

1. Клонируйте репозиторий:
   ```bash
   git clone https://github.com
   ```
2. Откройте проект в **Android Studio** (рекомендуется актуальная стабильная версия).
3. Дождитесь завершения синхронизации **Gradle**.
4. Выберите конфигурацию `app` и запустите сборку на эмуляторе или физическом устройстве.

---

## 📄 Документация и правовая информация

* [Политика конфиденциальности (Privacy Policy)](PRIVACY.md)
* [Условия использования (Terms and Conditions)](TERMS_AND_CONDITIONS.md)

---

## 📬 Контакты и поддержка

* **Разработчик:** Павел Супрунов ([jadjer](https://github.com/jadjer))
* **Email для связи:** [mail@jadjer.by](mailto:mail@jadjer.by)
* **Страница приложения:** [Valve Clearance Helper в Google Play](https://play.google.com/store/apps/details?id=by.jadjer.valveclearance)
