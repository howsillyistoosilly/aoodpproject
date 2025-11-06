import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.*;

public class Main extends JFrame {
    private JPanel mainContentPanel;
    private JPanel topNavPanel;
    private String currentTab = "HabIT!";

    // Database connection
    private Connection dbConnection;

    // Pomodoro timer variables
    private Timer pomodoroTimer;
    private int timeRemaining = 25 * 60; // 25 minutes in seconds
    private boolean isRunning = false;
    private JLabel timerLabel;
    private int completedPomodoros = 0;
    private JLabel pomodoroCountLabel;
    private JPanel pomodoroHistoryPanel;
    private JProgressBar progressBar;

    // Calendar variables
    private java.util.Map<String, java.util.List<String>> calendarEvents = new java.util.HashMap<>();
    private JPanel calendarGridPanel;
    private JLabel monthYearLabel;
    private java.time.LocalDate currentCalendarDate;

    // Dashboard variables
    private JLabel dashboardPomoCountLabel;
    private JPanel dashboardEventListPanel;

    // Custom colors to match the dark theme from image
    private static final Color DARK_BG = new Color(40, 40, 65);
    private static final Color DARKER_BG = new Color(30, 30, 50);
    private static final Color CONTENT_BG = new Color(45, 45, 70);
    private static final Color ACCENT_GREEN = new Color(120, 200, 140);
    private static final Color ACCENT_YELLOW = new Color(240, 220, 120);
    private static final Color TEXT_COLOR = new Color(180, 180, 200);
    private static final Color NAV_TEXT = new Color(160, 160, 180);
    private static final Color BUTTON_HOVER = new Color(60, 60, 90);
    private static final Color BORDER_COLOR = new Color(80, 120, 160);

    // --- NEW: Standardized Fonts ---
    private static final Font BASE_FONT = new Font("Segoe UI", Font.PLAIN, 16);
    private static final Font BOLD_FONT = new Font("Segoe UI", Font.BOLD, 18);


    public Main() {
        initializeDatabase();
        initializeUI();
        loadDataFromDatabase();
    }

    // --- NEW: Override paint for Antialiasing ---
    /**
     * Overriding paint to enable Antialiasing for the entire application.
     * This makes fonts and borders look smooth and "fresh".
     */
    @Override
    public void paint(Graphics g) {
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        super.paint(g);
    }

    private void initializeDatabase() {
        try {
            // Load SQLite JDBC driver
            Class.forName("org.sqlite.JDBC");

            // Create database connection
            dbConnection = DriverManager.getConnection("jdbc:sqlite:habbit.db");

            // Create tables if they don't exist
            Statement stmt = dbConnection.createStatement();

            // Pomodoro sessions table
            stmt.execute("CREATE TABLE IF NOT EXISTS pomodoro_sessions (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "session_number INTEGER," +
                    "completed_time TEXT," +
                    "duration INTEGER," +
                    "date TEXT)");

            // Calendar events table
            stmt.execute("CREATE TABLE IF NOT EXISTS calendar_events (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "event_date TEXT," +
                    "event_text TEXT)");

            // Habits/Tasks table
            stmt.execute("CREATE TABLE IF NOT EXISTS habits (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "habit_text TEXT," +
                    "is_completed INTEGER DEFAULT 0," +
                    "created_date TEXT)");

            stmt.close();
            System.out.println("Database initialized successfully!");

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Database Error: " + e.getMessage() +
                            "\nMake sure SQLite JDBC driver is in your classpath!",
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadDataFromDatabase() {
        loadPomodoroSessions();
        loadCalendarEvents();
    }

    private void loadPomodoroSessions() {
        try {
            String today = java.time.LocalDate.now().toString();
            Statement stmt = dbConnection.createStatement();
            ResultSet rs = stmt.executeQuery(
                    "SELECT COUNT(*) as count FROM pomodoro_sessions WHERE date = '" + today + "'");

            if (rs.next()) {
                completedPomodoros = rs.getInt("count");
                if (pomodoroCountLabel != null) {
                    updatePomodoroCount();
                }
            }
            rs.close();
            stmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadCalendarEvents() {
        try {
            Statement stmt = dbConnection.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT event_date, event_text FROM calendar_events");

            calendarEvents.clear();
            while (rs.next()) {
                String date = rs.getString("event_date");
                String text = rs.getString("event_text");

                if (!calendarEvents.containsKey(date)) {
                    calendarEvents.put(date, new java.util.ArrayList<>());
                }
                calendarEvents.get(date).add(text);
            }
            rs.close();
            stmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void savePomodoroSession(int sessionNum, String time, int duration) {
        try {
            String today = java.time.LocalDate.now().toString();
            PreparedStatement pstmt = dbConnection.prepareStatement(
                    "INSERT INTO pomodoro_sessions (session_number, completed_time, duration, date) VALUES (?, ?, ?, ?)");
            pstmt.setInt(1, sessionNum);
            pstmt.setString(2, time);
            pstmt.setInt(3, duration);
            pstmt.setString(4, today);
            pstmt.executeUpdate();
            pstmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void saveCalendarEvent(String date, String eventText) {
        try {
            PreparedStatement pstmt = dbConnection.prepareStatement(
                    "INSERT INTO calendar_events (event_date, event_text) VALUES (?, ?)");
            pstmt.setString(1, date);
            pstmt.setString(2, eventText);
            pstmt.executeUpdate();
            pstmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void deleteCalendarEvent(String date, String eventText) {
        try {
            PreparedStatement pstmt = dbConnection.prepareStatement(
                    "DELETE FROM calendar_events WHERE event_date = ? AND event_text = ? LIMIT 1");
            pstmt.setString(1, date);
            pstmt.setString(2, eventText);
            pstmt.executeUpdate();
            pstmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void initializeUI() {
        setTitle("HabIT!");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1400, 800);
        setLocationRelativeTo(null);
        setResizable(true);

        // Set system look and feel
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Main layout
        setLayout(new BorderLayout());
        getContentPane().setBackground(DARK_BG);

        createTopNavigation();
        createMainContent();

        add(topNavPanel, BorderLayout.NORTH);
        add(mainContentPanel, BorderLayout.CENTER);
    }

    private void createTopNavigation() {
        topNavPanel = new JPanel(new BorderLayout());
        topNavPanel.setBackground(DARKER_BG);
        topNavPanel.setPreferredSize(new Dimension(0, 70));

        // Left side - Task label
        JLabel taskLabel = new JLabel("Task");
        taskLabel.setFont(BASE_FONT.deriveFont(18f)); // Use base font
        taskLabel.setForeground(NAV_TEXT);
        taskLabel.setBorder(new EmptyBorder(0, 30, 0, 0));

        // Right side - Navigation tabs
        JPanel navTabsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 20));
        navTabsPanel.setBackground(DARKER_BG);

        String[] tabs = {"HabIT!", "Task", "Pomo", "Calendar", "Settings"};
        for (String tab : tabs) {
            JButton navButton = createTopNavButton(tab);
            navTabsPanel.add(navButton);
        }

        topNavPanel.add(taskLabel, BorderLayout.WEST);
        topNavPanel.add(navTabsPanel, BorderLayout.EAST);
    }

    private JButton createTopNavButton(String text) {
        JButton button = new JButton(text);
        button.setBackground(DARKER_BG);
        button.setForeground(currentTab.equals(text) ? ACCENT_GREEN : NAV_TEXT);
        button.setFont(BASE_FONT); // Use base font
        button.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setContentAreaFilled(false);

        // Hover effects
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                if (!currentTab.equals(text)) {
                    button.setForeground(ACCENT_GREEN);
                }
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                if (!currentTab.equals(text)) {
                    button.setForeground(NAV_TEXT);
                }
            }
        });

        button.addActionListener(e -> switchTab(text));

        return button;
    }

    private void createMainContent() {
        mainContentPanel = new JPanel(new BorderLayout());
        mainContentPanel.setBackground(DARK_BG);

        updateMainContent();
    }

    private void switchTab(String tab) {
        currentTab = tab;
        updateNavButtons();
        updateMainContent();
    }

    private void updateNavButtons() {
        Component navTabsPanel = topNavPanel.getComponent(1);
        if (navTabsPanel instanceof JPanel) {
            Component[] components = ((JPanel) navTabsPanel).getComponents();
            String[] tabs = {"HabIT!", "Task", "Pomo", "Calendar", "Settings"};

            for (int i = 0; i < Math.min(components.length, tabs.length); i++) {
                if (components[i] instanceof JButton) {
                    JButton button = (JButton) components[i];
                    if (tabs[i].equals(currentTab)) {
                        button.setForeground(ACCENT_GREEN);
                    } else {
                        button.setForeground(NAV_TEXT);
                    }
                }
            }
        }
    }

    private void updateMainContent() {
        mainContentPanel.removeAll();

        if (currentTab.equals("HabIT!")) {
            // Create the main HabIT! view similar to the image
            createHabITMainView();
        } else {
            // Create content for other tabs
            JPanel contentArea = createTabContent(currentTab);
            mainContentPanel.add(contentArea, BorderLayout.CENTER);
        }

        mainContentPanel.revalidate();
        mainContentPanel.repaint();
    }

    private void createHabITMainView() {
        // Split the main area into left content panel and right frame area
        JPanel splitPanel = new JPanel(new BorderLayout());
        splitPanel.setBackground(DARK_BG);

        // Left side - main content area (similar to the blue frame in image)
        JPanel leftContentPanel = new JPanel();
        leftContentPanel.setLayout(new BorderLayout());
        leftContentPanel.setBackground(CONTENT_BG);
        leftContentPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 2),
                new EmptyBorder(60, 60, 60, 60)
        ));

        // HabIT! title in the center
        JLabel habITTitle = new JLabel("HabIT!");
        habITTitle.setFont(new Font("Monospace", Font.BOLD, 48)); // Monospace is stylistic here
        habITTitle.setForeground(ACCENT_GREEN);
        habITTitle.setHorizontalAlignment(SwingConstants.LEFT);

        // Add some decorative elements or subtitle
        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setBackground(CONTENT_BG);
        titlePanel.add(habITTitle, BorderLayout.WEST);

        leftContentPanel.add(titlePanel, BorderLayout.NORTH);

        // --- RIGHT PANEL (DASHBOARD) MODIFIED ---
        JPanel rightPanel = new JPanel();
        rightPanel.setLayout(new BoxLayout(rightPanel, BoxLayout.Y_AXIS)); // Use BoxLayout to stack
        rightPanel.setBackground(DARKER_BG);
        rightPanel.setPreferredSize(new Dimension(400, 0));
        rightPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        // Dashboard Title
        JLabel dashboardTitle = new JLabel("Today's Overview");
        dashboardTitle.setFont(BOLD_FONT.deriveFont(22f)); // Use bold font
        dashboardTitle.setForeground(ACCENT_GREEN);
        dashboardTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        dashboardTitle.setBorder(new EmptyBorder(0, 0, 20, 0));
        rightPanel.add(dashboardTitle);

        // --- Pomodoro Widget ---
        JPanel pomoWidget = new JPanel(new BorderLayout());
        pomoWidget.setBackground(DARK_BG);
        pomoWidget.setBorder(BorderFactory.createLineBorder(BUTTON_HOVER, 1));
        pomoWidget.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120)); // Constrain height

        JLabel pomoWidgetTitle = new JLabel("Daily Pomodoros", SwingConstants.CENTER);
        pomoWidgetTitle.setFont(BOLD_FONT.deriveFont(16f)); // Use bold font
        pomoWidgetTitle.setForeground(TEXT_COLOR);
        pomoWidgetTitle.setBorder(new EmptyBorder(10, 0, 5, 0));
        pomoWidget.add(pomoWidgetTitle, BorderLayout.NORTH);

        // Initialize the new dashboard label
        dashboardPomoCountLabel = new JLabel(String.valueOf(completedPomodoros), SwingConstants.CENTER);
        dashboardPomoCountLabel.setFont(new Font("Monospace", Font.BOLD, 48)); // Stylistic
        dashboardPomoCountLabel.setForeground(ACCENT_YELLOW);
        pomoWidget.add(dashboardPomoCountLabel, BorderLayout.CENTER);

        rightPanel.add(pomoWidget);
        rightPanel.add(Box.createVerticalStrut(20)); // Spacer

        // --- Calendar Widget ---
        JPanel calendarWidget = new JPanel(new BorderLayout());
        calendarWidget.setBackground(DARK_BG);
        calendarWidget.setBorder(BorderFactory.createLineBorder(BUTTON_HOVER, 1));
        calendarWidget.setMinimumSize(new Dimension(0, 200)); // Give it some space

        JLabel calendarWidgetTitle = new JLabel("Upcoming Events", SwingConstants.CENTER);
        calendarWidgetTitle.setFont(BOLD_FONT.deriveFont(16f)); // Use bold font
        calendarWidgetTitle.setForeground(TEXT_COLOR);
        calendarWidgetTitle.setBorder(new EmptyBorder(10, 0, 10, 0));
        calendarWidget.add(calendarWidgetTitle, BorderLayout.NORTH);

        // Initialize the event list panel
        dashboardEventListPanel = new JPanel();
        dashboardEventListPanel.setLayout(new BoxLayout(dashboardEventListPanel, BoxLayout.Y_AXIS));
        dashboardEventListPanel.setBackground(DARK_BG);

        JScrollPane eventScroll = new JScrollPane(dashboardEventListPanel);
        eventScroll.setBackground(DARK_BG);
        eventScroll.setBorder(new EmptyBorder(5, 10, 5, 10));
        calendarWidget.add(eventScroll, BorderLayout.CENTER);

        rightPanel.add(calendarWidget);
        rightPanel.add(Box.createVerticalGlue()); // Pushes everything up

        // --- END OF RIGHT PANEL ---

        // Add panels to split panel
        splitPanel.add(leftContentPanel, BorderLayout.CENTER);
        splitPanel.add(rightPanel, BorderLayout.EAST);

        mainContentPanel.add(splitPanel, BorderLayout.CENTER);

        // Finally, populate the calendar widget
        updateDashboardCalendar();
    }

    private JPanel createTabContent(String tab) {
        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(DARK_BG);
        content.setBorder(new EmptyBorder(40, 40, 40, 40));

        // Title for current section
        JLabel sectionTitle = new JLabel(tab);
        sectionTitle.setFont(BOLD_FONT.deriveFont(36f)); // Use bold font
        sectionTitle.setForeground(ACCENT_GREEN);
        sectionTitle.setHorizontalAlignment(SwingConstants.CENTER);
        sectionTitle.setBorder(new EmptyBorder(0, 0, 40, 0));

        content.add(sectionTitle, BorderLayout.NORTH);

        switch (tab) {
            case "Task":
                content.add(createTaskPanel(), BorderLayout.CENTER);
                break;
            case "Pomo":
                content.add(createPomodoroPanel(), BorderLayout.CENTER);
                break;
            case "Calendar":
                content.add(createCalendarPanel(), BorderLayout.CENTER);
                break;
            case "Settings":
                content.add(createSettingsPanel(), BorderLayout.CENTER);
                break;
        }

        return content;
    }

    private JPanel createTaskPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(DARK_BG);

        // Habits list area
        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(DARK_BG);

        // Task input area
        JPanel inputPanel = new JPanel(new FlowLayout());
        inputPanel.setBackground(DARK_BG);

        JTextField taskInput = new JTextField(30);
        taskInput.setBackground(DARKER_BG);
        taskInput.setForeground(TEXT_COLOR);
        taskInput.setFont(BASE_FONT.deriveFont(14f)); // Use base font
        taskInput.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BUTTON_HOVER),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));

        JButton addButton = new JButton("Add Habit");
        addButton.setBackground(ACCENT_GREEN);
        addButton.setBackground(Color.BLACK);
        addButton.setFont(BOLD_FONT.deriveFont(14f)); // Use bold font
        addButton.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        addButton.setFocusPainted(false);
        addButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        addButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String habitText = taskInput.getText().trim();
                if (!habitText.isEmpty()) {
                    // Add the new habit to the UI
                    listPanel.add(createHabitItem(habitText));
                    listPanel.revalidate(); // Refresh the list panel
                    listPanel.repaint();
                    taskInput.setText(""); // Clear the input field

                    // TODO: You should also save this to your database
                    // You'll need to create a 'saveHabit' method for this
                }
            }
        });

        inputPanel.add(taskInput);
        inputPanel.add(addButton);

        // This is now just the scroll pane wrapper
        JScrollPane scrollPane = new JScrollPane(listPanel);
        scrollPane.setBackground(DARK_BG);
        scrollPane.setBorder(null);

        // Sample habits (You should replace this with loading from your DB)
        String[] sampleHabits = {"Morning Exercise - 30 min", "Read Books - 25 min", "Meditation - 10 min", "Drink Water - 8 glasses", "Journal Writing - 15 min"};
        for (String habit : sampleHabits) {
            listPanel.add(createHabitItem(habit));
        }

        panel.add(inputPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    // --- MODIFIED: createHabitItem ---
    private JPanel createHabitItem(String habitText) {
        JPanel habitPanel = new JPanel(new BorderLayout());
        habitPanel.setBackground(DARKER_BG);
        habitPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BUTTON_HOVER),
                BorderFactory.createEmptyBorder(15, 15, 15, 15)
        ));
        habitPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        habitPanel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); // NEW

        JCheckBox checkbox = new JCheckBox();
        checkbox.setBackground(DARKER_BG);
        checkbox.setForeground(ACCENT_GREEN);
        // Make checkbox non-clickable directly, so panel handles it
        checkbox.setFocusable(false);

        JLabel habitLabel = new JLabel(habitText);
        habitLabel.setForeground(TEXT_COLOR);
        habitLabel.setFont(BASE_FONT); // Use base font

        // NEW: Helper method to update visuals (strikethrough)
        ActionListener visualUpdater = e -> updateHabitVisuals(habitLabel, checkbox, habitText);
        checkbox.addActionListener(visualUpdater);

        // NEW: MouseListener for hover and click-anywhere
        habitPanel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                checkbox.setSelected(!checkbox.isSelected());
                updateHabitVisuals(habitLabel, checkbox, habitText);
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                habitPanel.setBackground(BUTTON_HOVER);
                checkbox.setBackground(BUTTON_HOVER);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                habitPanel.setBackground(DARKER_BG);
                checkbox.setBackground(DARKER_BG);
            }
        });

        habitPanel.add(checkbox, BorderLayout.WEST);
        habitPanel.add(habitLabel, BorderLayout.CENTER);

        // Add margin between habits
        habitPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(5, 0, 5, 0),
                habitPanel.getBorder()
        ));

        return habitPanel;
    }

    // --- NEW: Helper for Habit Item Visuals ---
    private void updateHabitVisuals(JLabel label, JCheckBox checkbox, String originalText) {
        if (checkbox.isSelected()) {
            // Apply strikethrough and dim
            label.setText("<html><strike>" + originalText + "</strike></html>");
            label.setForeground(NAV_TEXT);
        } else {
            // Remove strikethrough and restore color
            label.setText(originalText);
            label.setForeground(TEXT_COLOR);
        }
    }


    private JPanel createPomodoroPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(DARK_BG);

        // Top section - Stats
        JPanel statsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        statsPanel.setBackground(DARK_BG);
        statsPanel.setBorder(new EmptyBorder(20, 0, 0, 0));

        pomodoroCountLabel = new JLabel("Completed Today: " + completedPomodoros + " 🍅");
        pomodoroCountLabel.setFont(BOLD_FONT.deriveFont(20f)); // Use bold font
        pomodoroCountLabel.setForeground(ACCENT_GREEN);
        statsPanel.add(pomodoroCountLabel);

        // Center section - Timer display with progress bar
        JPanel timerPanel = new JPanel(new BorderLayout());
        timerPanel.setBackground(DARK_BG);

        timerLabel = new JLabel(formatTime(timeRemaining), SwingConstants.CENTER);
        timerLabel.setFont(new Font("Monospace", Font.BOLD, 72)); // Stylistic
        timerLabel.setForeground(ACCENT_YELLOW);
        timerLabel.setBorder(new EmptyBorder(30, 0, 20, 0));

        // Progress bar
        JPanel progressPanel = new JPanel(new BorderLayout());
        progressPanel.setBackground(DARK_BG);
        progressPanel.setBorder(new EmptyBorder(0, 100, 30, 100));

        progressBar = new JProgressBar(0, 25 * 60);
        progressBar.setValue(0);
        progressBar.setStringPainted(true);
        progressBar.setString("0%");
        progressBar.setPreferredSize(new Dimension(0, 30));
        progressBar.setBackground(DARKER_BG);
        progressBar.setForeground(ACCENT_GREEN);
        progressBar.setBorder(BorderFactory.createLineBorder(BUTTON_HOVER, 2));

        progressPanel.add(progressBar, BorderLayout.CENTER);

        timerPanel.add(timerLabel, BorderLayout.CENTER);
        timerPanel.add(progressPanel, BorderLayout.SOUTH);

        // Control buttons
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        controlPanel.setBackground(DARK_BG);
        controlPanel.setBorder(new EmptyBorder(0, 0, 20, 0));

        // --- BUTTONS MODIFIED TO BLACK ---
        JButton startButton = createStyledButton("Start", Color.BLACK, ACCENT_GREEN.darker());
        startButton.addActionListener(e -> startPomodoro());

        JButton pauseButton = createStyledButton("Pause", Color.BLACK, new Color(100, 100, 130).darker());
        pauseButton.addActionListener(e -> pausePomodoro());

        JButton resetButton = createStyledButton("Reset", Color.BLACK, new Color(80, 80, 110).darker());
        resetButton.addActionListener(e -> resetPomodoro());

        JButton skipButton = createStyledButton("Skip", Color.BLACK, new Color(180, 140, 100).darker());
        skipButton.addActionListener(e -> skipPomodoro());
        // --- END OF MODIFICATION ---

        controlPanel.add(startButton);
        controlPanel.add(pauseButton);
        controlPanel.add(resetButton);
        controlPanel.add(skipButton);

        // History section
        JPanel historySection = new JPanel(new BorderLayout());
        historySection.setBackground(DARK_BG);
        historySection.setBorder(new EmptyBorder(10, 40, 20, 40));

        JLabel historyTitle = new JLabel("Session History");
        historyTitle.setFont(BOLD_FONT.deriveFont(18f)); // Use bold font
        historyTitle.setForeground(TEXT_COLOR);
        historyTitle.setBorder(new EmptyBorder(0, 0, 10, 0));

        pomodoroHistoryPanel = new JPanel();
        pomodoroHistoryPanel.setLayout(new BoxLayout(pomodoroHistoryPanel, BoxLayout.Y_AXIS));
        pomodoroHistoryPanel.setBackground(DARK_BG);

        JScrollPane historyScroll = new JScrollPane(pomodoroHistoryPanel);
        historyScroll.setBackground(DARK_BG);
        historyScroll.setBorder(BorderFactory.createLineBorder(BUTTON_HOVER));
        historyScroll.setPreferredSize(new Dimension(0, 150));

        historySection.add(historyTitle, BorderLayout.NORTH);
        historySection.add(historyScroll, BorderLayout.CENTER);

        // Assemble everything
        JPanel mainContent = new JPanel(new BorderLayout());
        mainContent.setBackground(DARK_BG);
        mainContent.add(statsPanel, BorderLayout.NORTH);
        mainContent.add(timerPanel, BorderLayout.CENTER);
        mainContent.add(controlPanel, BorderLayout.SOUTH);

        panel.add(mainContent, BorderLayout.CENTER);
        panel.add(historySection, BorderLayout.SOUTH);

        return panel;
    }
    // --- MODIFIED: createStyledButton ---
    private JButton createStyledButton(String text, Color bgColor, Color hoverColor) {
        JButton button = new JButton(text);
        button.setBackground(bgColor);
        button.setForeground(Color.WHITE); // Make text white for better contrast
        button.setFont(BOLD_FONT.deriveFont(16f)); // Use bold font
        button.setBorder(BorderFactory.createEmptyBorder(15, 35, 15, 35));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setOpaque(true);

        // NEW: Darker color for the "pressed" state
        Color pressedColor = hoverColor.darker();

        // Hover effect
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBackground(hoverColor);
            }
            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBackground(bgColor);
            }
            // NEW: Pressed and Released feedback
            public void mousePressed(java.awt.event.MouseEvent evt) {
                button.setBackground(pressedColor);
            }
            public void mouseReleased(java.awt.event.MouseEvent evt) {
                // Check if mouse is still over the button
                if (button.getMousePosition() != null && button.getMousePosition().x > 0) {
                    button.setBackground(hoverColor);
                } else {
                    button.setBackground(bgColor);
                }
            }
        });

        return button;
    }

    private void startPomodoro() {
        if (!isRunning) {
            isRunning = true;

            if (pomodoroTimer == null) {
                pomodoroTimer = new Timer(1000, new ActionListener() {
                    @Override
                    public void actionPerformed(ActionEvent e) {
                        if (timeRemaining > 0) {
                            timeRemaining--;
                            timerLabel.setText(formatTime(timeRemaining));
                            updateProgressBar();
                        } else {
                            pomodoroTimer.stop();
                            isRunning = false;
                            completedPomodoros++;
                            updatePomodoroCount();
                            addPomodoroToHistory();
                            JOptionPane.showMessageDialog(Main.this,
                                    "Pomodoro Complete! Time for a break!",
                                    "Well Done!",
                                    JOptionPane.INFORMATION_MESSAGE);
                            resetPomodoro();
                        }
                    }
                });
            }
            pomodoroTimer.start();
        }
    }

    private void skipPomodoro() {
        if (pomodoroTimer != null) {
            pomodoroTimer.stop();
        }
        isRunning = false;
        completedPomodoros++;
        updatePomodoroCount();
        addPomodoroToHistory();
        JOptionPane.showMessageDialog(Main.this,
                "Pomodoro Skipped! Session counted.",
                "Skipped",
                JOptionPane.INFORMATION_MESSAGE);
        resetPomodoro();
    }

    private void updateProgressBar() {
        if (progressBar != null) {
            int elapsed = (25 * 60) - timeRemaining;
            progressBar.setValue(elapsed);
            int percentage = (int) ((elapsed / (25.0 * 60)) * 100);
            progressBar.setString(percentage + "%");
        }
    }

    private void updatePomodoroCount() {
        if (pomodoroCountLabel != null) {
            pomodoroCountLabel.setText("Completed Today: " + completedPomodoros + " 🍅");
        }
        // Update dashboard label
        if (dashboardPomoCountLabel != null) {
            dashboardPomoCountLabel.setText(String.valueOf(completedPomodoros));
        }
    }

    private void addPomodoroToHistory() {
        if (pomodoroHistoryPanel != null) {
            JPanel historyItem = new JPanel(new BorderLayout());
            historyItem.setBackground(DARKER_BG);
            historyItem.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BUTTON_HOVER),
                    BorderFactory.createEmptyBorder(10, 15, 10, 15)
            ));
            historyItem.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));

            // Get current time
            java.time.LocalTime now = java.time.LocalTime.now();
            java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("HH:mm");
            String timeStr = now.format(formatter);

            // Save to database
            savePomodoroSession(completedPomodoros, timeStr, 25);

            JLabel sessionLabel = new JLabel("🍅 Session #" + completedPomodoros);
            sessionLabel.setForeground(ACCENT_GREEN);
            sessionLabel.setFont(BOLD_FONT.deriveFont(14f)); // Use bold font

            JLabel timeLabel = new JLabel(timeStr);
            timeLabel.setForeground(TEXT_COLOR);
            timeLabel.setFont(BASE_FONT.deriveFont(14f)); // Use base font

            JLabel durationLabel = new JLabel("25 min");
            durationLabel.setForeground(ACCENT_YELLOW);
            durationLabel.setFont(BASE_FONT.deriveFont(14f)); // Use base font

            JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            leftPanel.setBackground(DARKER_BG);
            leftPanel.add(sessionLabel);
            leftPanel.add(timeLabel);

            historyItem.add(leftPanel, BorderLayout.WEST);
            historyItem.add(durationLabel, BorderLayout.EAST);

            // Add with margin
            historyItem.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createEmptyBorder(5, 0, 5, 0),
                    historyItem.getBorder()
            ));

            pomodoroHistoryPanel.add(historyItem, 0); // Add to top
            pomodoroHistoryPanel.revalidate();
            pomodoroHistoryPanel.repaint();
        }
    }

    private void pausePomodoro() {
        if (isRunning && pomodoroTimer != null) {
            pomodoroTimer.stop();
            isRunning = false;
        }
    }

    private void resetPomodoro() {
        if (pomodoroTimer != null) {
            pomodoroTimer.stop();
        }
        isRunning = false;
        timeRemaining = 25 * 60;
        if (timerLabel != null) {
            timerLabel.setText(formatTime(timeRemaining));
        }
        if (progressBar != null) {
            progressBar.setValue(0);
            progressBar.setString("0%");
        }
    }

    private String formatTime(int seconds) {
        int minutes = seconds / 60;
        int secs = seconds % 60;
        return String.format("%02d:%02d", minutes, secs);
    }

    private JPanel createCalendarPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(DARK_BG);
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        // Initialize current date
        currentCalendarDate = java.time.LocalDate.now();

        // Top navigation panel
        JPanel navPanel = new JPanel(new BorderLayout());
        navPanel.setBackground(DARK_BG);
        navPanel.setBorder(new EmptyBorder(0, 0, 20, 0));

        JButton prevButton = createStyledButton("<", DARK_BG, BUTTON_HOVER);
        prevButton.setForeground(TEXT_COLOR); // Adjust text color for non-accent button
        prevButton.addActionListener(e -> changeMonth(-1));

        JButton nextButton = createStyledButton(">", DARK_BG, BUTTON_HOVER);
        nextButton.setForeground(TEXT_COLOR); // Adjust text color for non-accent button
        nextButton.addActionListener(e -> changeMonth(1));

        monthYearLabel = new JLabel("", SwingConstants.CENTER);
        monthYearLabel.setFont(BOLD_FONT.deriveFont(24f)); // Use bold font
        monthYearLabel.setForeground(ACCENT_GREEN);
        updateMonthYearLabel();

        navPanel.add(prevButton, BorderLayout.WEST);
        navPanel.add(monthYearLabel, BorderLayout.CENTER);
        navPanel.add(nextButton, BorderLayout.EAST);

        // Days of week header
        JPanel daysHeader = new JPanel(new GridLayout(1, 7));
        daysHeader.setBackground(DARK_BG);
        daysHeader.setBorder(new EmptyBorder(0, 0, 10, 0));

        String[] daysOfWeek = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
        for (String day : daysOfWeek) {
            JLabel dayLabel = new JLabel(day, SwingConstants.CENTER);
            dayLabel.setFont(BOLD_FONT.deriveFont(14f)); // Use bold font
            dayLabel.setForeground(TEXT_COLOR);
            daysHeader.add(dayLabel);
        }

        // Calendar grid
        calendarGridPanel = new JPanel(new GridLayout(0, 7, 5, 5));
        calendarGridPanel.setBackground(DARK_BG);

        updateCalendarGrid();

        // Assemble
        JPanel topSection = new JPanel(new BorderLayout());
        topSection.setBackground(DARK_BG);
        topSection.add(navPanel, BorderLayout.NORTH);
        topSection.add(daysHeader, BorderLayout.SOUTH);

        panel.add(topSection, BorderLayout.NORTH);
        panel.add(calendarGridPanel, BorderLayout.CENTER);

        return panel;
    }

    private void changeMonth(int delta) {
        currentCalendarDate = currentCalendarDate.plusMonths(delta);
        updateMonthYearLabel();
        updateCalendarGrid();
    }

    private void updateMonthYearLabel() {
        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy");
        monthYearLabel.setText(currentCalendarDate.format(formatter));
    }

    private void updateCalendarGrid() {
        calendarGridPanel.removeAll();

        // Get first day of month
        java.time.LocalDate firstOfMonth = currentCalendarDate.withDayOfMonth(1);
        int firstDayOfWeek = firstOfMonth.getDayOfWeek().getValue() % 7; // 0 = Sunday
        int daysInMonth = currentCalendarDate.lengthOfMonth();

        // Add empty cells before first day
        for (int i = 0; i < firstDayOfWeek; i++) {
            JPanel emptyCell = new JPanel();
            emptyCell.setBackground(DARK_BG);
            calendarGridPanel.add(emptyCell);
        }

        // Add day cells
        java.time.LocalDate today = java.time.LocalDate.now();
        for (int day = 1; day <= daysInMonth; day++) {
            final int currentDay = day;
            java.time.LocalDate cellDate = currentCalendarDate.withDayOfMonth(day);

            JPanel dayCell = new JPanel(new BorderLayout());
            dayCell.setBackground(DARKER_BG);
            dayCell.setBorder(BorderFactory.createLineBorder(BUTTON_HOVER, 1));
            dayCell.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            // Highlight today
            if (cellDate.equals(today)) {
                dayCell.setBackground(new Color(60, 80, 100));
                dayCell.setBorder(BorderFactory.createLineBorder(ACCENT_GREEN, 2));
            }

            JLabel dayLabel = new JLabel(String.valueOf(day), SwingConstants.CENTER);
            dayLabel.setFont(BOLD_FONT.deriveFont(16f)); // Use bold font
            dayLabel.setForeground(TEXT_COLOR);
            dayLabel.setBorder(new EmptyBorder(5, 5, 5, 5));

            // Check for events
            String dateKey = cellDate.toString();
            JPanel eventIndicator = new JPanel();
            eventIndicator.setBackground(DARKER_BG);

            if (calendarEvents.containsKey(dateKey) && !calendarEvents.get(dateKey).isEmpty()) {
                JLabel eventDot = new JLabel("●");
                eventDot.setForeground(ACCENT_YELLOW);
                eventDot.setFont(new Font("Arial", Font.PLAIN, 12)); // Dot is fine as-is
                eventIndicator.add(eventDot);
            }

            dayCell.add(dayLabel, BorderLayout.NORTH);
            dayCell.add(eventIndicator, BorderLayout.CENTER);

            // Click handler
            dayCell.addMouseListener(new java.awt.event.MouseAdapter() {
                public void mouseClicked(java.awt.event.MouseEvent evt) {
                    showEventDialog(cellDate);
                }

                public void mouseEntered(java.awt.event.MouseEvent evt) {
                    if (!cellDate.equals(today)) {
                        dayCell.setBackground(BUTTON_HOVER);
                    }
                }

                public void mouseExited(java.awt.event.MouseEvent evt) {
                    if (!cellDate.equals(today)) {
                        dayCell.setBackground(DARKER_BG);
                    }
                }
            });

            calendarGridPanel.add(dayCell);
        }

        calendarGridPanel.revalidate();
        calendarGridPanel.repaint();
    }

    private void showEventDialog(java.time.LocalDate date) {
        String dateKey = date.toString();
        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("MMMM dd, yyyy");

        // Get existing events
        java.util.List<String> events = calendarEvents.getOrDefault(dateKey, new java.util.ArrayList<>());

        // Create dialog
        JDialog dialog = new JDialog(this, "Events for " + date.format(formatter), true);
        dialog.setLayout(new BorderLayout());
        dialog.setSize(400, 300);
        dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(DARK_BG);

        // Event list
        JPanel eventListPanel = new JPanel();
        eventListPanel.setLayout(new BoxLayout(eventListPanel, BoxLayout.Y_AXIS));
        eventListPanel.setBackground(DARK_BG);

        for (String event : events) {
            JPanel eventItem = new JPanel(new BorderLayout());
            eventItem.setBackground(DARKER_BG);
            eventItem.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BUTTON_HOVER),
                    BorderFactory.createEmptyBorder(10, 10, 10, 10)
            ));
            eventItem.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));

            JLabel eventLabel = new JLabel(event);
            eventLabel.setForeground(TEXT_COLOR);
            eventLabel.setFont(BASE_FONT.deriveFont(14f)); // Use base font

            JButton deleteBtn = new JButton("✕");
            deleteBtn.setBackground(new Color(220, 100, 100));
            deleteBtn.setForeground(Color.WHITE);
            deleteBtn.setFocusPainted(false);
            deleteBtn.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
            deleteBtn.addActionListener(e -> {
                events.remove(event);
                deleteCalendarEvent(dateKey, event);
                if (events.isEmpty()) {
                    calendarEvents.remove(dateKey);
                }
                dialog.dispose();
                updateCalendarGrid();
                updateDashboardCalendar(); // Update dashboard
            });

            eventItem.add(eventLabel, BorderLayout.CENTER);
            eventItem.add(deleteBtn, BorderLayout.EAST);

            eventListPanel.add(eventItem);
            eventListPanel.add(Box.createVerticalStrut(5));
        }

        JScrollPane scrollPane = new JScrollPane(eventListPanel);
        scrollPane.setBackground(DARK_BG);
        scrollPane.setBorder(new EmptyBorder(10, 10, 10, 10));

        // Add event section
        JPanel addPanel = new JPanel(new BorderLayout());
        addPanel.setBackground(DARK_BG);
        addPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JTextField eventInput = new JTextField();
        eventInput.setBackground(DARKER_BG);
        eventInput.setForeground(TEXT_COLOR);
        eventInput.setFont(BASE_FONT.deriveFont(14f)); // Use base font
        eventInput.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BUTTON_HOVER),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)
        ));

        JButton addButton = createStyledButton("Add Event", ACCENT_GREEN, ACCENT_GREEN.darker());
        addButton.addActionListener(e -> {
            String eventText = eventInput.getText().trim();
            if (!eventText.isEmpty()) {
                if (!calendarEvents.containsKey(dateKey)) {
                    calendarEvents.put(dateKey, new java.util.ArrayList<>());
                }
                calendarEvents.get(dateKey).add(eventText);
                saveCalendarEvent(dateKey, eventText);
                dialog.dispose();
                updateCalendarGrid();
                updateDashboardCalendar(); // Update dashboard
            }
        });

        addPanel.add(eventInput, BorderLayout.CENTER);
        addPanel.add(addButton, BorderLayout.EAST);

        dialog.add(scrollPane, BorderLayout.CENTER);
        dialog.add(addPanel, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }

    private void updateDashboardCalendar() {
        if (dashboardEventListPanel == null) return; // Don't run if UI isn't built yet

        dashboardEventListPanel.removeAll();
        java.time.LocalDate today = java.time.LocalDate.now();

        // 1. Get all date keys and sort them
        java.util.List<java.time.LocalDate> upcomingDates = new java.util.ArrayList<>();
        for (String dateKey : calendarEvents.keySet()) {
            try {
                java.time.LocalDate date = java.time.LocalDate.parse(dateKey);
                if (!date.isBefore(today)) { // Only add today or future dates
                    upcomingDates.add(date);
                }
            } catch (java.time.format.DateTimeParseException e) {
                // Ignore bad data if any
            }
        }
        java.util.Collections.sort(upcomingDates); // Sort dates chronologically

        // 2. Display the first few (e.g., 7) events
        int eventCount = 0;
        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("MMM dd");

        for (java.time.LocalDate date : upcomingDates) {
            java.util.List<String> eventsOnDay = calendarEvents.get(date.toString());
            for (String eventText : eventsOnDay) {
                if (eventCount >= 7) break; // Stop after 7 events

                String labelText = "• " + date.format(formatter) + ": " + eventText;
                JLabel eventLabel = new JLabel(labelText);
                eventLabel.setForeground(TEXT_COLOR);
                eventLabel.setFont(BASE_FONT.deriveFont(14f)); // Use base font
                eventLabel.setBorder(new EmptyBorder(4, 8, 4, 8)); // Padding
                dashboardEventListPanel.add(eventLabel);
                eventCount++;
            }
            if (eventCount >= 7) break;
        }

        // 3. Show a message if no events are found
        if (eventCount == 0) {
            JLabel noEventsLabel = new JLabel("No upcoming events.");
            noEventsLabel.setForeground(NAV_TEXT);
            noEventsLabel.setFont(BASE_FONT.deriveFont(Font.ITALIC, 14f)); // Use base font
            noEventsLabel.setBorder(new EmptyBorder(4, 8, 4, 8));
            dashboardEventListPanel.add(noEventsLabel);
        }

        dashboardEventListPanel.revalidate();
        dashboardEventListPanel.repaint();
    }

    private JPanel createSettingsPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(DARK_BG);
        panel.setBorder(new EmptyBorder(20, 0, 0, 0));

        String[] settings = {"Dark Theme", "Notifications", "Sound Effects", "Auto-save", "Habit Reminders"};
        for (String setting : settings) {
            JPanel settingPanel = new JPanel(new BorderLayout());
            settingPanel.setBackground(DARK_BG);
            settingPanel.setBorder(new EmptyBorder(10, 0, 10, 0));
            settingPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));

            JLabel settingLabel = new JLabel(setting);
            settingLabel.setForeground(TEXT_COLOR);
            settingLabel.setFont(BASE_FONT.deriveFont(18f)); // Use base font

            JCheckBox settingCheckbox = new JCheckBox();
            settingCheckbox.setBackground(DARK_BG);
            settingCheckbox.setForeground(ACCENT_GREEN);
            settingCheckbox.setSelected(true);

            settingPanel.add(settingLabel, BorderLayout.WEST);
            settingPanel.add(settingCheckbox, BorderLayout.EAST);

            panel.add(settingPanel);
        }

        return panel;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }

            new Main().setVisible(true);
        });
    }
}