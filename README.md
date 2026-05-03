# HabIT! 🍅

![Java](https://img.shields.io/badge/Java-8%2B-orange?style=flat-square&logo=java)
![SQLite](https://img.shields.io/badge/Database-SQLite-blue?style=flat-square&logo=sqlite)
![License](https://img.shields.io/badge/License-MIT-green?style=flat-square)

A Java Swing desktop productivity app combining **habit tracking**, a **Pomodoro timer**, and **calendar event management** — all in a sleek dark-themed interface.

> ⚠️ This project is actively being developed. Some features are still in progress.

---

## Screenshots

> _Add screenshots here once available — e.g. `![Dashboard](screenshots/dashboard.png)`_

---

## Features

| Tab | What it does |
|---|---|
| 🏠 **HabIT!** | Dashboard — daily Pomodoro count + upcoming events at a glance |
| ✅ **Task** | Add and check off daily habits with a strikethrough effect |
| 🍅 **Pomo** | 25-min Pomodoro timer with progress bar and session history |
| 📅 **Calendar** | Monthly calendar with per-day event creation and deletion |
| ⚙️ **Settings** | Toggle preferences for theme, notifications, sound, and more |

---

## Getting Started

### Prerequisites

- Java 8 or higher
- [SQLite JDBC Driver](https://github.com/xerial/sqlite-jdbc/releases) (`sqlite-jdbc-*.jar`)

### Installation

1. **Clone the repo:**
   ```bash
   git clone https://github.com/your-username/habit.git
   cd habit
   ```

2. **Download the SQLite JDBC driver** and place the `.jar` in the project directory.

3. **Compile:**
   ```bash
   # macOS / Linux
   javac -cp .:sqlite-jdbc-*.jar Main.java

   # Windows
   javac -cp .;sqlite-jdbc-*.jar Main.java
   ```

4. **Run:**
   ```bash
   # macOS / Linux
   java -cp .:sqlite-jdbc-*.jar Main

   # Windows
   java -cp .;sqlite-jdbc-*.jar Main
   ```

A `habbit.db` SQLite database file is created automatically in the working directory on first run.

---

## Project Structure

```
habit/
├── Main.java          # Application entry point and all UI logic
├── habbit.db          # Auto-generated SQLite database (gitignored)
└── sqlite-jdbc-*.jar  # Required dependency (not included in repo)
```

---

## Database Schema

| Table | Columns | Description |
|---|---|---|
| `pomodoro_sessions` | id, session_number, completed_time, duration, date | Logs each completed or skipped session |
| `calendar_events` | id, event_date, event_text | Stores events keyed by ISO date string |
| `habits` | id, habit_text, is_completed, created_date | Stores habit entries and completion state |

---

## Known Limitations

- [ ] Habit completion state resets on app restart (not yet persisted)
- [ ] Settings toggles are UI-only and don't affect behavior yet
- [ ] No short/long break timer between Pomodoro sessions

---

## Contributing

Contributions are welcome! To get started:

1. Fork the repository
2. Create a feature branch: `git checkout -b feature/your-feature`
3. Commit your changes: `git commit -m 'Add some feature'`
4. Push to the branch: `git push origin feature/your-feature`
5. Open a Pull Request

---

## License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.
