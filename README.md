# ♟ MyChess

Десктопное шахматное приложение на Java (Swing) с интеграцией движка **Stockfish** для оценки позиций в реальном времени.

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)
![Maven](https://img.shields.io/badge/Maven-3-blue?logo=apachemaven)
![License](https://img.shields.io/badge/License-MIT-green)

---

## ✨ Возможности

- 🎮 **Полноценная игра в шахматы** — два игрока за одним экраном
- 🤖 **Оценка позиции через Stockfish** — динамическая шкала оценки сбоку от доски
- ♛ **Превращение пешки** — выбор фигуры через всплывающее окно
- 🏰 **Рокировка** — короткая и длинная, с проверкой всех правил
- ⚔️ **Взятие на проходе** — полная поддержка en passant
- ✅ **Шах и мат** — автоматическое определение конца игры
- 🔄 **Ничья** — определение ничьи при троекратном повторении позиции
- 🔙 **Навигация по ходам** — кнопки «Назад» / «Вперёд» для просмотра истории партии
- 🎯 **Стрелки-подсказки** — рисование стрелок правой кнопкой мыши (как на chess.com)
- 🔁 **Начать заново** — перезапуск партии после мата/ничьей

## 📸 Скриншот

> *Добавьте скриншот игры — поместите файл `screenshot.png` в корень проекта и раскомментируйте строку ниже:*
>
> <!-- ![Screenshot](screenshot.png) -->

---

## 🛠 Требования

- **Java 21** (или новее)
- **Apache Maven 3.6+**
- **Stockfish** — шахматный движок ([скачать](https://stockfishchess.org/download/))

## 🚀 Установка и запуск

### 1. Клонирование репозитория

```bash
git clone https://github.com/<your-username>/chess.git
cd chess
```

### 2. Установка Stockfish

Скачайте [Stockfish](https://stockfishchess.org/download/) и поместите `stockfish.exe` (Windows) или `stockfish` (Linux/Mac) в корневую директорию проекта.

Либо укажите путь к движку через системное свойство:

```bash
java -Dstockfish.path=/path/to/stockfish -jar target/chess-1.0-SNAPSHOT.jar
```

Либо добавьте Stockfish в `PATH`.

### 3. Сборка и запуск

```bash
# Сборка
mvn clean package

# Запуск
java -jar target/chess-1.0-SNAPSHOT.jar
```

Или из IDE — запустите класс `com.company.Main`.

---

## 🏗 Структура проекта

```
chess/
├── pom.xml                          # Maven конфигурация
├── figures/
│   └── basic/                       # PNG-спрайты шахматных фигур
│       ├── black_bishop.png
│       ├── black_king.png
│       ├── ...
│       └── white_rook.png
└── src/
    └── main/
        └── java/
            └── com/company/
                ├── Main.java            # Точка входа
                ├── Controller.java      # Игровая логика, рендеринг, Stockfish
                ├── View.java            # Swing UI, навигация по ходам
                ├── Movement.java        # Генерация допустимых ходов
                ├── Piece.java           # Enum шахматных фигур
                ├── PieceColor.java      # Enum цветов (WHITE/BLACK)
                ├── StockfishEngine.java # Интеграция с UCI-движком Stockfish
                ├── GameButton.java      # Стилизованная Swing-кнопка
                └── Line.java            # Вспомогательный класс для стрелок
```

## 🎮 Управление

| Действие                     | Управление               |
|------------------------------|--------------------------|
| Выбрать и переместить фигуру | Левая кнопка мыши        |
| Нарисовать стрелку           | Правая кнопка мыши (зажать и отпустить) |
| Удалить стрелку              | Повторный клик правой кнопкой |
| Навигация по ходам           | Кнопки `<` и `>` внизу доски |

---

## 📄 Лицензия

Этот проект распространяется под лицензией [MIT](LICENSE).

---

> **Примечание:** Stockfish распространяется под лицензией GPL-3.0 и не включён в этот репозиторий. Скачайте его отдельно с [stockfishchess.org](https://stockfishchess.org/).
