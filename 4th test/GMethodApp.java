import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import javax.swing.*;
import javax.swing.Timer;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * G-Method: A Simplified Approach for Balancing Chemical Equation
 * Fun, animated Java Swing app (single file).
 *
 * Features
 *  - Sign up / log in. Every account keeps its own saved history (stored in ~/.gmethod).
 *  - Learn, Practice, Balance Calculator, Progress, Profile, History, Tips, Example modal.
 *  - Colors, floating bubbles, button hover animations, page fades, confetti, animated progress.
 *  - Relaxing ambient music generated live (no audio files needed).
 *
 * Compile:  javac GMethodApp.java
 * Run:      java GMethodApp
 */
public class GMethodApp extends JFrame {

    // ---------- Palette ----------
    static final Color INK = new Color(30, 27, 75);
    static final Color PURPLE = new Color(124, 58, 237);
    static final Color INDIGO = new Color(79, 70, 229);
    static final Color PINK = new Color(236, 72, 153);
    static final Color TEAL = new Color(20, 184, 166);
    static final Color ORANGE = new Color(249, 115, 22);
    static final Color SKY = new Color(14, 165, 233);
    static final Color GREEN = new Color(22, 163, 74);
    static final Color RED = new Color(225, 29, 72);
    static final Color MUTED = new Color(100, 100, 140);
    static final Color BG = new Color(246, 243, 255);
    static final Color LINE = new Color(221, 214, 254);
    static final Color SOFT = new Color(243, 240, 255);
    static final Color GREEN_BG = new Color(220, 252, 231);
    static final Color RED_BG = new Color(255, 228, 230);
    static final Color[] RAINBOW = {PURPLE, PINK, ORANGE, TEAL, SKY, INDIGO};

    // ---------- Services ----------
    final AccountStore store = new AccountStore();
    final AmbientMusic music = new AmbientMusic();
    final ConfettiLayer confetti = new ConfettiLayer();
    final List<JButton> musicButtons = new ArrayList<>();
    String currentUser = null;
    final List<String[]> history = new ArrayList<>();   // {date, equation, result}, newest first

    // ---------- Navigation ----------
    final CardLayout rootLayout = new CardLayout();
    final JPanel root = new JPanel(rootLayout);
    final CardLayout pageLayout = new CardLayout();
    final FadePanel pages = new FadePanel(pageLayout);
    final String[][] NAV = {
        {"\uD83C\uDFE0  Home", "home"}, {"\uD83D\uDCD6  Learn", "learn"}, {"\u270F  Practice", "practice"},
        {"\uD83E\uDDEE  Calculator", "calc"}, {"\u269B  Periodic Table", "periodic"}, {"\uD83D\uDCCA  Progress", "progress"}, {"\uD83D\uDC64  Profile", "profile"}
    };
    final List<NavButton> navButtons = new ArrayList<>();
    final JLabel statsLabel = label("", 13, true, Color.WHITE);
    FunButton userButton;

    // ---------- Login widgets ----------
    boolean signUpMode = false;
    JTextField userField = new JTextField();
    JTextField emailField = new JTextField();
    JPasswordField passField = new JPasswordField();
    JLabel errorLabel = label(" ", 12, true, RED);
    JLabel loginTitle = label("Welcome Back!", 24, true, INK);
    JLabel loginHint = label("", 12, false, MUTED);
    FunButton authBtn;
    JToggleButton tabLogin, tabSign;
    JPanel loginForm;

    // ---------- Home / profile ----------
    JLabel homeGreeting;
    final JPanel homeRecent = new JPanel();
    final JLabel profileName = label("Student", 18, true, INK);
    final JLabel profileEmail = label("", 12, false, MUTED);
    final JLabel profileStats = label("", 12, false, MUTED);
    final Avatar avatar = new Avatar();

    // ---------- Practice ----------
    final String[] QUESTIONS = {
        "C3H8 + O2 -> CO2 + H2O", "H2 + O2 -> H2O", "KClO3 -> KCl + O2", "Na + Cl2 -> NaCl",
        "Al + O2 -> Al2O3", "Al2(SO4)3 + NaOH -> Al(OH)3 + Na2SO4", "Fe + O2 -> Fe2O3",
        "CH4 + O2 -> CO2 + H2O", "N2 + H2 -> NH3", "C2H6 + O2 -> CO2 + H2O", "Mg + HCl -> MgCl2 + H2",
        "Zn + CuSO4 -> ZnSO4 + Cu", "NaCl + AgNO3 -> AgCl + NaNO3", "H2O2 -> H2O + O2",
        "Ca(OH)2 + H3PO4 -> Ca3(PO4)2 + H2O"
    };
    static final String[] CATEGORIES = {"Combination", "Decomposition", "Single Displacement", "Double Displacement", "Combustion"};
    int qIndex = 0;
    String[] curLeft = new String[0], curRight = new String[0];
    JTextField[] inputs = new JTextField[0];
    final JLabel qCount = label("", 13, true, PURPLE);
    final JProgressBar qBar = new JProgressBar(0, QUESTIONS.length);
    final JLabel eqLabel = new JLabel("", SwingConstants.CENTER);
    final JPanel inputRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 6));

    // ---------- Result ----------
    final RoundPanel banner = new RoundPanel(new GridLayout(0, 1, 0, 6), GREEN_BG, 28);
    final JLabel verdict = new JLabel("", SwingConstants.CENTER);
    final JLabel verdictSub = new JLabel("", SwingConstants.CENTER);
    final JLabel solutionLbl = new JLabel("", SwingConstants.CENTER);

    // ---------- History / progress ----------
    DefaultTableModel historyModel;
    String historyFilter = "All";
    final Ring ring = new Ring();
    final JPanel barsPanel = new JPanel(new GridLayout(0, 1, 0, 10));
    final JPanel progressRecent = new JPanel();

    // ---------- Learn ----------
    int step = 0;
    final String[][] STEPS = {
        {"Identify the Elements", "List all the elements found in the equation.",
            "<b>Example:</b><br>H<sub>2</sub> + O<sub>2</sub> &rarr; H<sub>2</sub>O<br><br>Elements: H, O"},
        {"Balance the Elements", "Count the atoms of each element on both sides.",
            "Left: H = 2, O = 2<br>Right: H = 2, O = 1<br><br>Oxygen is not balanced yet."},
        {"Keep Groups Together", "Polyatomic groups like SO4, OH and NO3 that appear on BOTH sides stay together, so count each group as ONE unit.",
            "Al<sub>2</sub>(SO<sub>4</sub>)<sub>3</sub> + NaOH &rarr; Al(OH)<sub>3</sub> + Na<sub>2</sub>SO<sub>4</sub><br><br>"
            + "Count <b>SO<sub>4</sub></b> as one unit: 3 on the left, 1 on the right.<br>"
            + "Fewer on the right &rarr; add more Na<sub>2</sub>SO<sub>4</sub> until it is 3."},
        {"Apply Coefficients", "Place whole-number coefficients in front of formulas (never change subscripts).",
            "Put a 2 in front of H<sub>2</sub>O, then a 2 in front of H<sub>2</sub>:<br><br>2H<sub>2</sub> + O<sub>2</sub> &rarr; 2H<sub>2</sub>O"},
        {"Check the Equation", "Recount every atom on both sides.",
            "Left: H = 4, O = 2<br>Right: H = 4, O = 2<br><br>Both sides match!"},
        {"Final Answer", "Write the final equation using the smallest whole numbers.",
            "2H<sub>2</sub> + O<sub>2</sub> &rarr; 2H<sub>2</sub>O"}
    };
    final JPanel stepList = new JPanel();
    final JPanel stepBody = new JPanel(new BorderLayout());
    final JLabel stepCount = label("", 14, true, PURPLE);
    FunButton stepNext, stepBack;

    // ---------- Calculator ----------
    final JTextField calcInput = new JTextField();
    final JLabel calcEq = new JLabel("", SwingConstants.CENTER);
    final JPanel calcChips = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 6));
    final DefaultTableModel calcModel = new DefaultTableModel(
        new String[]{"Element / Group", "Before (left \u2192 right)", "After (left \u2192 right)", "Balanced?", "How it adds up"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    final JLabel calcSteps = new JLabel("", SwingConstants.LEFT);
    Timer typeTimer;
    final JCheckBox groupMode = new JCheckBox("Keep polyatomic groups together (SO4, OH, NO3\u2026) \u2014 count each as one unit", true);
    FunButton traceBtn;
    List<String> lastTrace = null;
    String lastTraceEq = "";

    // ---------- Periodic table + games ----------
    final CardLayout periodicLayout = new CardLayout();
    final JPanel periodicBody = new JPanel(periodicLayout);
    FunButton tabExplore, tabPlay;
    final List<ElementCell> cells = new ArrayList<>();
    final JLabel infoSym = new JLabel("?", SwingConstants.CENTER);
    final JLabel infoName = label("Click an element!", 20, true, INK);
    final JLabel infoMeta = label("Tap any box to see its name, number and family.", 13, false, MUTED);
    final RoundPanel infoBox = new RoundPanel(new BorderLayout(), SOFT, 20);

    static final int ROUND = 10;
    final JComboBox<String> modeBox = new JComboBox<>(new String[]{
        "Element symbol \u2192 name  (A/B/C/D)",
        "Element name \u2192 symbol  (A/B/C/D)",
        "Type the element name",
        "Polyatomic ion \u2192 name  (A/B/C/D)",
        "Polyatomic name \u2192 formula  (A/B/C/D)"});
    final JComboBox<String> rangeBox = new JComboBox<>(new String[]{
        "First 20 elements (easy)", "First 54 elements (medium)", "All 118 elements (hard)"});
    final JLabel gStatus = label("Pick a game and press Start!", 14, true, PURPLE);
    final JLabel gQuestion = new JLabel("", SwingConstants.CENTER);
    final JLabel gFeedback = new JLabel(" ", SwingConstants.CENTER);
    final JLabel gBest = label("", 12, true, MUTED);
    final FunButton[] gOpt = new FunButton[4];
    final JTextField gType = new JTextField();
    final CardLayout gCards = new CardLayout();
    final JPanel gAnswer = new JPanel(gCards);
    final Action[] gKeyActs = new Action[4];
    int gQ = 0, gScore = 0, gStreak = 0, gCorrectIdx = 0, gModeNow = 0;
    boolean gActive = false, gLocked = false;
    String gAnswerText = "";
    String[] gAccept = new String[0];

    // =====================================================================
    public GMethodApp() {
        super("G-Method");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1180, 760);
        setMinimumSize(new Dimension(980, 660));
        setLocationRelativeTo(null);

        root.add(buildSplash(), "splash");
        root.add(buildLogin(), "login");
        root.add(buildMain(), "main");
        setContentPane(root);
        setGlassPane(confetti);
        confetti.setVisible(false);

        loadQuestion();
        refreshLearn();
        refreshAll();
    }

    // =====================================================================
    // 1. SPLASH
    // =====================================================================
    JPanel buildSplash() {
        BubblePanel p = new BubblePanel(new Color(109, 40, 217), new Color(236, 72, 153));
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));

        FlaskIcon flask = new FlaskIcon(120, 150);
        flask.setAlignmentX(CENTER_ALIGNMENT);
        JLabel title = label("G-Method", 56, true, Color.WHITE);
        title.setAlignmentX(CENTER_ALIGNMENT);
        JLabel sub = label("<html><div style='text-align:center'>A Simplified Approach for<br>Balancing Chemical Equation</div></html>", 22, false, Color.WHITE);
        sub.setAlignmentX(CENTER_ALIGNMENT);
        JLabel tag = label("Learn  \u2022  Practice  \u2022  Improve", 16, true, new Color(255, 237, 213));
        tag.setAlignmentX(CENTER_ALIGNMENT);

        FunButton start = new FunButton("Get Started  \u2192", PURPLE, PURPLE, true);
        start.setFont(new Font("SansSerif", Font.BOLD, 17));
        start.setBorder(new EmptyBorder(12, 34, 12, 34));
        start.setAlignmentX(CENTER_ALIGNMENT);
        start.addActionListener(e -> rootLayout.show(root, "login"));

        FunButton musicBtn = musicButton(Color.WHITE);
        musicBtn.setAlignmentX(CENTER_ALIGNMENT);

        box.add(flask);
        box.add(Box.createVerticalStrut(6));
        box.add(title);
        box.add(Box.createVerticalStrut(10));
        box.add(sub);
        box.add(Box.createVerticalStrut(12));
        box.add(tag);
        box.add(Box.createVerticalStrut(30));
        box.add(start);
        box.add(Box.createVerticalStrut(14));
        box.add(musicBtn);
        p.add(box);
        return p;
    }

    FunButton musicButton(Color color) {
        FunButton b = new FunButton("\uD83C\uDFB5 Music: Off", color, color, true);
        b.outlineFill = null;
        b.addActionListener(e -> toggleMusic());
        musicButtons.add(b);
        return b;
    }

    void toggleMusic() {
        if (music.isRunning()) {
            music.stop();
        } else {
            try {
                music.start();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Sorry, I couldn't open your speakers.\n" + ex.getMessage());
            }
        }
        refreshMusicButtons();
    }

    void refreshMusicButtons() {
        String t = music.isRunning() ? "\uD83C\uDFB5 Music: On" : "\uD83C\uDFB5 Music: Off";
        for (JButton b : musicButtons) b.setText(t);
    }

    // =====================================================================
    // 2. LOGIN / SIGN UP
    // =====================================================================
    JPanel buildLogin() {
        JPanel p = new JPanel(new GridLayout(1, 2));

        BubblePanel left = new BubblePanel(new Color(79, 70, 229), new Color(14, 165, 233));
        JPanel lbox = new JPanel();
        lbox.setOpaque(false);
        lbox.setLayout(new BoxLayout(lbox, BoxLayout.Y_AXIS));
        FlaskIcon f = new FlaskIcon(90, 115);
        f.setAlignmentX(CENTER_ALIGNMENT);
        JLabel t = label("G-Method", 38, true, Color.WHITE);
        t.setAlignmentX(CENTER_ALIGNMENT);
        JLabel s = label("<html><div style='text-align:center'>A Simplified Approach for<br>Balancing Chemical Equation</div></html>", 14, false, Color.WHITE);
        s.setAlignmentX(CENTER_ALIGNMENT);
        lbox.add(f); lbox.add(Box.createVerticalStrut(8)); lbox.add(t); lbox.add(Box.createVerticalStrut(8)); lbox.add(s);
        left.add(lbox);

        JPanel right = new JPanel(new GridBagLayout());
        right.setBackground(Color.WHITE);
        loginForm = new JPanel();
        loginForm.setOpaque(false);
        loginForm.setLayout(new BoxLayout(loginForm, BoxLayout.Y_AXIS));
        loginForm.setPreferredSize(new Dimension(350, 470));

        tabLogin = tab("Login");
        tabSign = tab("Sign Up");
        ButtonGroup bg = new ButtonGroup();
        bg.add(tabLogin); bg.add(tabSign);
        tabLogin.addActionListener(e -> setMode(false));
        tabSign.addActionListener(e -> setMode(true));
        JPanel tabs = new JPanel(new GridLayout(1, 2));
        tabs.setOpaque(false);
        tabs.add(tabLogin); tabs.add(tabSign);
        tabs.setMaximumSize(new Dimension(350, 36));

        userField.setBorder(titled("Username"));
        emailField.setBorder(titled("Email"));
        passField.setBorder(titled("Password"));
        for (JTextField tf : new JTextField[]{userField, emailField, passField}) {
            tf.setMaximumSize(new Dimension(350, 52));
            tf.setFont(new Font("SansSerif", Font.PLAIN, 14));
        }
        passField.addActionListener(e -> submitAuth());

        authBtn = new FunButton("Log In", PURPLE, PINK, false);
        authBtn.setMaximumSize(new Dimension(350, 42));
        authBtn.addActionListener(e -> submitAuth());

        JLabel hintNote = label("<html>Your progress is saved to your own account on this computer.</html>", 11, false, MUTED);

        JComponent[] all = {loginTitle, loginHint, tabs, userField, emailField, passField, errorLabel, authBtn, hintNote};
        for (JComponent c : all) c.setAlignmentX(LEFT_ALIGNMENT);
        loginForm.add(loginTitle);
        loginForm.add(Box.createVerticalStrut(4));
        loginForm.add(loginHint);
        loginForm.add(Box.createVerticalStrut(14));
        loginForm.add(tabs);
        loginForm.add(Box.createVerticalStrut(14));
        loginForm.add(userField);
        loginForm.add(Box.createVerticalStrut(8));
        loginForm.add(emailField);
        loginForm.add(Box.createVerticalStrut(8));
        loginForm.add(passField);
        loginForm.add(Box.createVerticalStrut(6));
        loginForm.add(errorLabel);
        loginForm.add(Box.createVerticalStrut(8));
        loginForm.add(authBtn);
        loginForm.add(Box.createVerticalStrut(14));
        loginForm.add(hintNote);
        right.add(loginForm);

        FunButton music = musicButton(PURPLE);
        music.outlineFill = Color.WHITE;
        JPanel rightWrap = new JPanel(new BorderLayout());
        rightWrap.setBackground(Color.WHITE);
        rightWrap.add(right, BorderLayout.CENTER);
        JPanel mp = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 10));
        mp.setOpaque(false);
        mp.add(music);
        rightWrap.add(mp, BorderLayout.SOUTH);

        p.add(left);
        p.add(rightWrap);
        setMode(false);
        return p;
    }

    JToggleButton tab(String text) {
        JToggleButton b = new JToggleButton(text);
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setFont(new Font("SansSerif", Font.BOLD, 14));
        b.setBorder(new MatteBorder(0, 0, 3, 0, LINE));
        b.addChangeListener(e -> {
            b.setBorder(new MatteBorder(0, 0, 3, 0, b.isSelected() ? PURPLE : LINE));
            b.setForeground(b.isSelected() ? PURPLE : MUTED);
        });
        return b;
    }

    void setMode(boolean signUp) {
        signUpMode = signUp;
        tabLogin.setSelected(!signUp);
        tabSign.setSelected(signUp);
        loginTitle.setText(signUp ? "Join the Lab! \uD83E\uDDEA" : "Welcome Back!");
        loginHint.setText(signUp ? "Create an account to save your progress." : "Log in to continue your learning journey.");
        authBtn.setText(signUp ? "Create Account" : "Log In");
        emailField.setVisible(signUp);
        errorLabel.setText(" ");
        loginForm.revalidate();
        loginForm.repaint();
    }

    void submitAuth() {
        String u = userField.getText().trim();
        String pw = new String(passField.getPassword());
        String err = signUpMode ? store.register(u, emailField.getText().trim(), pw) : store.login(u, pw);
        if (err != null) {
            errorLabel.setText(err);
            return;
        }
        onLogin(u);
    }

    void onLogin(String user) {
        currentUser = AccountStore.key(user);
        history.clear();
        history.addAll(store.loadHistory(currentUser));
        String name = store.displayName(currentUser);
        profileName.setText(name);
        profileEmail.setText(store.email(currentUser));
        homeGreeting.setText("Hello, " + name + "! \uD83D\uDC4B");
        userButton.setText("\uD83D\uDC64 " + name);
        avatar.letter = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
        avatar.repaint();
        userField.setText("");
        emailField.setText("");
        passField.setText("");
        errorLabel.setText(" ");
        qIndex = 0;
        loadQuestion();
        step = 0;
        refreshLearn();
        updateBest();
        loadAccountMusic();
        rootLayout.show(root, "main");
        show("home");
    }

    void logout() {
        currentUser = null;
        history.clear();
        setMode(false);
        rootLayout.show(root, "login");
    }

    void saveHistory() {
        if (currentUser != null) store.saveHistory(currentUser, history);
    }

    // =====================================================================
    // MAIN SHELL
    // =====================================================================
    JPanel buildMain() {
        JPanel shell = new JPanel(new BorderLayout());

        GradientPanel top = new GradientPanel(INDIGO, PURPLE, false);
        top.setLayout(new BorderLayout());
        top.setBorder(new EmptyBorder(8, 18, 8, 12));
        top.add(label("\u2697  G-Method", 16, true, Color.WHITE), BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);
        JSlider vol = new JSlider(0, 100, 40);
        vol.setOpaque(false);
        vol.setPreferredSize(new Dimension(90, 22));
        vol.setToolTipText("Music volume");
        vol.addChangeListener(e -> music.setVolume(vol.getValue() / 100f));
        FunButton musicBtn = musicButton(Color.WHITE);
        musicBtn.setBorder(new EmptyBorder(5, 12, 5, 12));
        userButton = new FunButton("\uD83D\uDC64 Student", Color.WHITE, Color.WHITE, true);
        userButton.outlineFill = null;
        userButton.setBorder(new EmptyBorder(5, 12, 5, 12));
        userButton.addActionListener(e -> show("profile"));
        right.add(statsLabel);
        right.add(vol);
        FunButton myMusic = new FunButton("\uD83C\uDFBC My Music", Color.WHITE, Color.WHITE, true);
        myMusic.outlineFill = null;
        myMusic.setBorder(new EmptyBorder(5, 12, 5, 12));
        myMusic.setToolTipText("Upload your own music from your computer (WAV works everywhere)");
        myMusic.addActionListener(e -> chooseMusic());
        FunButton bell = new FunButton("\uD83D\uDD14 Sounds: On", Color.WHITE, Color.WHITE, true);
        bell.outlineFill = null;
        bell.setBorder(new EmptyBorder(5, 12, 5, 12));
        bell.setToolTipText("Turn the correct / wrong answer sounds on or off");
        bell.addActionListener(e -> {
            Sfx.enabled = !Sfx.enabled;
            bell.setText(Sfx.enabled ? "\uD83D\uDD14 Sounds: On" : "\uD83D\uDD15 Sounds: Off");
            if (Sfx.enabled) Sfx.correct();
        });
        right.add(musicBtn);
        right.add(myMusic);
        right.add(bell);
        right.add(userButton);
        top.add(right, BorderLayout.EAST);
        shell.add(top, BorderLayout.NORTH);

        GradientPanel side = new GradientPanel(new Color(91, 33, 182), new Color(37, 99, 235), true);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setPreferredSize(new Dimension(190, 0));
        side.setBorder(new EmptyBorder(14, 0, 0, 0));
        for (String[] n : NAV) {
            NavButton b = new NavButton(n[0]);
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            b.addActionListener(e -> show(n[1]));
            navButtons.add(b);
            side.add(b);
            side.add(Box.createVerticalStrut(4));
        }
        shell.add(side, BorderLayout.WEST);

        pages.add(buildHome(), "home");
        pages.add(buildLearn(), "learn");
        pages.add(buildPractice(), "practice");
        pages.add(buildCalculator(), "calc");
        pages.add(buildPeriodic(), "periodic");
        pages.add(buildResult(), "result");
        pages.add(buildProgress(), "progress");
        pages.add(buildProfile(), "profile");
        pages.add(buildHistory(), "history");
        pages.add(buildTips(), "tips");
        shell.add(pages, BorderLayout.CENTER);
        return shell;
    }

    void show(String page) {
        refreshAll();
        pages.fade();
        pageLayout.show(pages, page);
        if (page.equals("progress")) ring.restart();
        String hi = page;
        if (page.equals("result") || page.equals("history")) hi = "practice";
        if (page.equals("tips")) hi = "learn";
        for (int i = 0; i < NAV.length; i++) navButtons.get(i).setActive(NAV[i][1].equals(hi));
    }

    // =====================================================================
    // 3. HOME
    // =====================================================================
    JPanel buildHome() {
        homeGreeting = label("Hello, Student! \uD83D\uDC4B", 26, true, INK);
        JPanel p = pageWith(homeGreeting, "Ready to balance some equations? Every try makes you stronger!");
        JPanel center = new JPanel(new BorderLayout(0, 16));
        center.setOpaque(false);

        JPanel cards = new JPanel(new GridLayout(2, 3, 16, 8));
        cards.setOpaque(false);
        cards.setPreferredSize(new Dimension(0, 320));
        cards.add(new FunCard("\uD83D\uDCD6", "Learn", "Step-by-step guide & examples", SKY, INDIGO, () -> show("learn")));
        cards.add(new FunCard("\u270F", "Practice", "Solve equations, get instant feedback", TEAL, GREEN, () -> show("practice")));
        cards.add(new FunCard("\uD83E\uDDEE", "Calculator", "Type any equation and watch it balance", ORANGE, PINK, () -> show("calc")));
        cards.add(new FunCard("\uD83D\uDCCA", "Progress", "Track your stars and streaks", PURPLE, PINK, () -> show("progress")));
        cards.add(new FunCard("\u269B", "Periodic Table", "Explore & memorize the elements", INDIGO, SKY, () -> { show("periodic"); periodicShow("explore"); }));
        cards.add(new FunCard("\uD83C\uDFAE", "Element Games", "A/B/C/D and type-the-name quizzes", PINK, ORANGE, () -> { show("periodic"); periodicShow("game"); }));
        center.add(cards, BorderLayout.NORTH);

        JPanel recentWrap = new JPanel(new BorderLayout(0, 8));
        recentWrap.setOpaque(false);
        recentWrap.add(label("Recent Activity", 15, true, INK), BorderLayout.NORTH);
        homeRecent.setLayout(new BoxLayout(homeRecent, BoxLayout.Y_AXIS));
        homeRecent.setOpaque(false);
        recentWrap.add(homeRecent, BorderLayout.CENTER);
        center.add(recentWrap, BorderLayout.CENTER);
        p.add(center, BorderLayout.CENTER);
        return p;
    }

    // =====================================================================
    // 4. LEARN
    // =====================================================================
    JPanel buildLearn() {
        JPanel p = page("Step-by-Step Guide", "Follow the steps and you can balance anything!");
        JPanel body = new JPanel(new BorderLayout(18, 0));
        body.setOpaque(false);

        RoundPanel listWrap = new RoundPanel(new BorderLayout(), Color.WHITE, 26);
        listWrap.edge = LINE;
        listWrap.setPreferredSize(new Dimension(240, 0));
        stepList.setLayout(new BoxLayout(stepList, BoxLayout.Y_AXIS));
        stepList.setOpaque(false);
        stepList.setBorder(new EmptyBorder(14, 14, 14, 14));
        listWrap.add(stepList, BorderLayout.NORTH);
        body.add(listWrap, BorderLayout.WEST);

        RoundPanel right = new RoundPanel(new BorderLayout(), Color.WHITE, 26);
        right.edge = LINE;
        right.setBorder(new EmptyBorder(18, 22, 18, 22));
        stepBody.setOpaque(false);
        right.add(stepBody, BorderLayout.CENTER);

        stepBack = new FunButton("\u2190 Back", PURPLE, PURPLE, true);
        stepNext = new FunButton("Next \u2192", PURPLE, PINK, false);
        FunButton tips = new FunButton("\uD83D\uDCA1 Quick Tips", ORANGE, ORANGE, true);
        tips.addActionListener(e -> show("tips"));
        stepBack.addActionListener(e -> { if (step > 0) { step--; refreshLearn(); } });
        stepNext.addActionListener(e -> {
            if (step < STEPS.length - 1) { step++; refreshLearn(); }
            else { step = 0; refreshLearn(); show("practice"); }
        });
        JPanel btns = new JPanel(new BorderLayout());
        btns.setOpaque(false);
        JPanel l = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        l.setOpaque(false);
        l.add(stepBack); l.add(tips);
        btns.add(l, BorderLayout.WEST);
        btns.add(stepNext, BorderLayout.EAST);
        right.add(btns, BorderLayout.SOUTH);
        body.add(right, BorderLayout.CENTER);

        headerRight(p, stepCount);
        p.add(body, BorderLayout.CENTER);
        return p;
    }

    void refreshLearn() {
        stepCount.setText((step + 1) + " / " + STEPS.length);
        stepList.removeAll();
        for (int i = 0; i < STEPS.length; i++) {
            final int idx = i;
            JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
            row.setOpaque(false);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            JLabel num = new JLabel(idx < step ? "\u2714" : String.valueOf(idx + 1), SwingConstants.CENTER) {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(idx == step ? PURPLE : (idx < step ? TEAL : SOFT));
                    g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            num.setPreferredSize(new Dimension(26, 26));
            num.setForeground(idx <= step ? Color.WHITE : MUTED);
            num.setFont(new Font("SansSerif", Font.BOLD, 12));
            row.add(num);
            row.add(label(STEPS[i][0], 12, i == step, i == step ? PURPLE : MUTED));
            row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            row.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { step = idx; refreshLearn(); }
            });
            stepList.add(row);
        }
        stepList.revalidate(); stepList.repaint();

        stepBody.removeAll();
        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        JLabel h = label((step + 1) + ". " + STEPS[step][0], 20, true, INK);
        JLabel d = label("<html>" + STEPS[step][1] + "</html>", 13, false, MUTED);
        JLabel ex = label("<html><div style='padding:10px;width:380px'>" + STEPS[step][2] + "</div></html>", 15, false, INK);
        ex.setOpaque(true);
        ex.setBackground(SOFT);
        ex.setVerticalAlignment(SwingConstants.TOP);
        ex.setBorder(new EmptyBorder(8, 8, 8, 8));
        ex.setMaximumSize(new Dimension(Integer.MAX_VALUE, 170));
        ex.setPreferredSize(new Dimension(300, 150));
        h.setAlignmentX(LEFT_ALIGNMENT); d.setAlignmentX(LEFT_ALIGNMENT); ex.setAlignmentX(LEFT_ALIGNMENT);
        inner.add(h); inner.add(Box.createVerticalStrut(6)); inner.add(d);
        inner.add(Box.createVerticalStrut(16)); inner.add(ex);
        stepBody.add(inner, BorderLayout.NORTH);
        stepBody.revalidate(); stepBody.repaint();

        stepBack.setEnabled(step > 0);
        stepNext.setText(step == STEPS.length - 1 ? "Let's Practice! \u2192" : "Next \u2192");
    }

    // =====================================================================
    // 5. PRACTICE
    // =====================================================================
    JPanel buildPractice() {
        JPanel p = page("Practice \u270F", "Balance the equation by typing whole numbers in the boxes.");
        JPanel hr = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        hr.setOpaque(false);
        qBar.setPreferredSize(new Dimension(150, 10));
        qBar.setForeground(PINK);
        qBar.setBorderPainted(false);
        hr.add(qBar); hr.add(qCount);
        headerRight(p, hr);

        RoundPanel card = new RoundPanel(null, Color.WHITE, 30);
        card.edge = LINE;
        card.setBorder(new EmptyBorder(22, 26, 22, 26));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JLabel prompt = label("Balance the following equation:", 14, true, INK);
        prompt.setAlignmentX(LEFT_ALIGNMENT);
        eqLabel.setFont(new Font("SansSerif", Font.PLAIN, 24));
        eqLabel.setForeground(INK);
        eqLabel.setOpaque(true);
        eqLabel.setBackground(SOFT);
        eqLabel.setBorder(new EmptyBorder(24, 10, 24, 10));
        eqLabel.setAlignmentX(LEFT_ALIGNMENT);
        eqLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));
        JLabel enter = label("Enter the coefficients (whole numbers):", 14, false, MUTED);
        enter.setAlignmentX(LEFT_ALIGNMENT);
        inputRow.setOpaque(false);
        inputRow.setAlignmentX(LEFT_ALIGNMENT);
        inputRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 72));

        FunButton check = new FunButton("Check Answer \u2714", PURPLE, PINK, false);
        check.setFont(new Font("SansSerif", Font.BOLD, 15));
        check.setAlignmentX(LEFT_ALIGNMENT);
        check.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        check.addActionListener(e -> checkAnswer());

        FunButton back = new FunButton("\u2190 Back", PURPLE, PURPLE, true);
        back.addActionListener(e -> show("home"));
        FunButton hint = new FunButton("\uD83D\uDCA1 Hint", ORANGE, ORANGE, true);
        hint.addActionListener(e -> giveHint());
        FunButton hist = new FunButton("\uD83D\uDCDC History", TEAL, TEAL, true);
        hist.addActionListener(e -> show("history"));
        FunButton skip = new FunButton("Skip \u2192", SKY, SKY, true);
        skip.addActionListener(e -> nextQuestion());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bottom.setOpaque(false);
        bottom.setAlignmentX(LEFT_ALIGNMENT);
        bottom.add(back); bottom.add(hint); bottom.add(hist); bottom.add(skip);

        card.add(prompt); card.add(Box.createVerticalStrut(10));
        card.add(eqLabel); card.add(Box.createVerticalStrut(22));
        card.add(enter); card.add(Box.createVerticalStrut(8));
        card.add(inputRow); card.add(Box.createVerticalStrut(22));
        card.add(check); card.add(Box.createVerticalStrut(14));
        card.add(bottom);
        card.add(Box.createVerticalGlue());
        p.add(card, BorderLayout.CENTER);
        return p;
    }

    void loadQuestion() {
        String q = QUESTIONS[qIndex];
        String[] sides = q.split("->");
        curLeft = splitSpecies(sides[0]);
        curRight = splitSpecies(sides[1]);
        eqLabel.setText(html(q.replace("->", "\u2192")));
        qCount.setText((qIndex + 1) + "/" + QUESTIONS.length);
        qBar.setValue(qIndex + 1);

        inputRow.removeAll();
        int n = curLeft.length + curRight.length;
        inputs = new JTextField[n];
        for (int i = 0; i < n; i++) {
            JTextField tf = new JTextField(3);
            tf.setHorizontalAlignment(SwingConstants.CENTER);
            tf.setFont(new Font("SansSerif", Font.BOLD, 18));
            tf.setForeground(PURPLE);
            tf.setBorder(new CompoundBorder(new LineBorder(PURPLE, 2, true), new EmptyBorder(4, 2, 4, 2)));
            tf.setPreferredSize(new Dimension(52, 40));
            tf.addActionListener(e -> checkAnswer());
            inputs[i] = tf;
            inputRow.add(tf);
            String f = i < curLeft.length ? curLeft[i] : curRight[i - curLeft.length];
            inputRow.add(label(html(f), 17, false, INK));
            if (i < curLeft.length - 1 || (i >= curLeft.length && i < n - 1)) inputRow.add(label("+", 17, true, PINK));
            else if (i == curLeft.length - 1) inputRow.add(label("\u2192", 17, true, PINK));
        }
        inputRow.revalidate();
        inputRow.repaint();
    }

    void giveHint() {
        int[] sol = balance(curLeft, curRight);
        if (sol == null) return;
        for (int i = 0; i < inputs.length; i++) {
            if (inputs[i].getText().trim().isEmpty()) {
                inputs[i].setText(String.valueOf(sol[i]));
                inputs[i].setBackground(new Color(254, 249, 195));
                return;
            }
        }
    }

    void nextQuestion() {
        qIndex = (qIndex + 1) % QUESTIONS.length;
        loadQuestion();
        show("practice");
    }

    void checkAnswer() {
        int n = inputs.length;
        int[] c = new int[n];
        try {
            for (int i = 0; i < n; i++) {
                c[i] = Integer.parseInt(inputs[i].getText().trim());
                if (c[i] <= 0) throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter whole numbers greater than 0 in every box.");
            return;
        }
        boolean ok = isBalanced(curLeft, curRight, c);
        if (ok) Sfx.correct(); else Sfx.wrong();
        int[] sol = balance(curLeft, curRight);
        history.add(0, new String[]{
            LocalDate.now().format(DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.ENGLISH)),
            QUESTIONS[qIndex], ok ? "Correct" : "Incorrect"});
        saveHistory();

        String[] good = {"\uD83C\uDF89 Atom-ic work!", "\uD83C\uDF89 Brilliant!", "\uD83C\uDF89 You're on fire!", "\uD83C\uDF89 Nailed it!"};
        String[] bad = {"\uD83D\uDCAA So close!", "\uD83D\uDCAA Keep going!", "\uD83D\uDCAA Almost there!"};
        Random rnd = new Random();
        banner.fill = ok ? GREEN_BG : RED_BG;
        verdict.setText(ok ? good[rnd.nextInt(good.length)] : bad[rnd.nextInt(bad.length)]);
        verdict.setForeground(ok ? GREEN : RED);
        if (ok) {
            boolean simplest = sol != null && Arrays.stream(c).sum() == Arrays.stream(sol).sum();
            verdictSub.setText(simplest ? "The equation is balanced! +10 XP" : "Balanced, but it can be reduced to smaller numbers. +10 XP");
        } else {
            String mm = mismatch(curLeft, curRight, c);
            verdictSub.setText(mm == null ? "The atoms are not equal on both sides." : "Not balanced yet \u2014 " + mm);
        }
        solutionLbl.setText(sol == null ? "" : html(formatBalanced(curLeft, curRight, sol)));
        for (JTextField tf : inputs) tf.setText("");
        show("result");
        banner.repaint();
        if (ok) confetti.burst();
    }

    // =====================================================================
    // 6. RESULT
    // =====================================================================
    JPanel buildResult() {
        JPanel p = page("Result", null);
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        banner.setBorder(new EmptyBorder(18, 18, 18, 18));
        verdict.setFont(new Font("SansSerif", Font.BOLD, 28));
        verdictSub.setFont(new Font("SansSerif", Font.PLAIN, 14));
        verdictSub.setForeground(INK);
        solutionLbl.setFont(new Font("SansSerif", Font.PLAIN, 22));
        solutionLbl.setForeground(INK);
        solutionLbl.setOpaque(true);
        solutionLbl.setBackground(Color.WHITE);
        solutionLbl.setBorder(new EmptyBorder(14, 12, 14, 12));
        banner.add(verdict); banner.add(verdictSub); banner.add(solutionLbl);
        banner.setAlignmentX(LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 190));

        JLabel sb = label("Step Breakdown", 15, true, INK);
        sb.setAlignmentX(LEFT_ALIGNMENT);
        RoundPanel steps = new RoundPanel(new GridLayout(0, 1, 0, 2), Color.WHITE, 22);
        steps.edge = LINE;
        steps.setBorder(new EmptyBorder(8, 8, 8, 8));
        String[] names = {"1. Identify the elements", "2. Balance the elements", "3. Apply coefficients", "4. Check the equation"};
        for (int i = 0; i < names.length; i++) {
            JLabel l = label("  \u2714   " + names[i], 14, false, RAINBOW[i]);
            l.setBorder(new EmptyBorder(6, 8, 6, 8));
            steps.add(l);
        }
        steps.setAlignmentX(LEFT_ALIGNMENT);
        steps.setMaximumSize(new Dimension(Integer.MAX_VALUE, 170));

        FunButton another = new FunButton("\uD83C\uDFB2 Try Another", PURPLE, PURPLE, true);
        FunButton next = new FunButton("Next Question \u2192", PURPLE, PINK, false);
        another.addActionListener(e -> { qIndex = new Random().nextInt(QUESTIONS.length); loadQuestion(); show("practice"); });
        next.addActionListener(e -> nextQuestion());
        JPanel btns = new JPanel(new BorderLayout());
        btns.setOpaque(false);
        btns.add(another, BorderLayout.WEST);
        btns.add(next, BorderLayout.EAST);
        btns.setAlignmentX(LEFT_ALIGNMENT);
        btns.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        body.add(banner); body.add(Box.createVerticalStrut(16));
        body.add(sb); body.add(Box.createVerticalStrut(6));
        body.add(steps); body.add(Box.createVerticalStrut(16));
        body.add(btns);
        p.add(body, BorderLayout.CENTER);
        return p;
    }

    // =====================================================================
    // CALCULATOR
    // =====================================================================
    JPanel buildCalculator() {
        JPanel p = page("Balance Calculator \uD83E\uDDEE", "Type any equation and watch it balance itself. Use -> or = between the sides.");
        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);

        JPanel inputWrap = new JPanel(new BorderLayout(10, 0));
        inputWrap.setOpaque(false);
        calcInput.setFont(new Font("SansSerif", Font.PLAIN, 20));
        calcInput.setBorder(new CompoundBorder(new LineBorder(PURPLE, 2, true), new EmptyBorder(8, 12, 8, 12)));
        calcInput.setToolTipText("Example: Fe + O2 -> Fe2O3");
        calcInput.addActionListener(e -> runCalc());
        FunButton go = new FunButton("\u2696 Balance It!", PURPLE, PINK, false);
        go.setFont(new Font("SansSerif", Font.BOLD, 15));
        go.addActionListener(e -> runCalc());
        FunButton clear = new FunButton("Clear", MUTED, MUTED, true);
        clear.addActionListener(e -> clearCalc());
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        traceBtn = new FunButton("\uD83D\uDCCB G-Method Steps", TEAL, TEAL, true);
        traceBtn.setEnabled(false);
        traceBtn.addActionListener(e -> showTrace());
        btns.add(go); btns.add(traceBtn); btns.add(clear);
        inputWrap.add(calcInput, BorderLayout.CENTER);
        inputWrap.add(btns, BorderLayout.EAST);

        JPanel examples = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        examples.setOpaque(false);
        examples.add(label("Try:", 12, true, MUTED));
        String[] ex = {"H2 + O2 -> H2O", "C3H8 + O2 -> CO2 + H2O", "Fe + O2 -> Fe2O3", "Al2(SO4)3 + NaOH -> Al(OH)3 + Na2SO4"};
        for (int i = 0; i < ex.length; i++) {
            final String eq = ex[i];
            FunButton chip = new FunButton(html(eq), RAINBOW[i], RAINBOW[i], true);
            chip.setFont(new Font("SansSerif", Font.PLAIN, 12));
            chip.setBorder(new EmptyBorder(5, 12, 5, 12));
            chip.addActionListener(e -> { calcInput.setText(eq); runCalc(); });
            examples.add(chip);
        }
        JPanel north = new JPanel(new BorderLayout(0, 6));
        north.setOpaque(false);
        groupMode.setOpaque(false);
        groupMode.setFont(new Font("SansSerif", Font.BOLD, 12));
        groupMode.setForeground(PURPLE);
        groupMode.addActionListener(e -> { if (!calcInput.getText().trim().isEmpty()) runCalc(false); });
        north.add(inputWrap, BorderLayout.NORTH);
        north.add(examples, BorderLayout.CENTER);
        north.add(groupMode, BorderLayout.SOUTH);
        body.add(north, BorderLayout.NORTH);

        RoundPanel result = new RoundPanel(new BorderLayout(0, 8), Color.WHITE, 30);
        result.edge = LINE;
        result.setBorder(new EmptyBorder(14, 18, 14, 18));

        calcEq.setFont(new Font("SansSerif", Font.BOLD, 28));
        calcEq.setForeground(PURPLE);
        calcEq.setPreferredSize(new Dimension(0, 70));
        calcChips.setOpaque(false);
        JPanel topPart = new JPanel(new BorderLayout());
        topPart.setOpaque(false);
        topPart.add(calcEq, BorderLayout.NORTH);
        topPart.add(calcChips, BorderLayout.CENTER);
        result.add(topPart, BorderLayout.NORTH);

        JTable table = new JTable(calcModel);
        table.setRowHeight(28);
        table.setShowVerticalLines(false);
        table.setFont(new Font("SansSerif", Font.PLAIN, 14));
        table.getTableHeader().setBackground(SOFT);
        table.getTableHeader().setForeground(PURPLE);
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 13));
        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < table.getColumnCount(); i++) table.getColumnModel().getColumn(i).setCellRenderer(center);
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(new LineBorder(LINE));
        sp.setPreferredSize(new Dimension(0, 150));
        result.add(sp, BorderLayout.CENTER);

        calcSteps.setFont(new Font("SansSerif", Font.PLAIN, 13));
        calcSteps.setForeground(INK);
        result.add(calcSteps, BorderLayout.SOUTH);
        body.add(result, BorderLayout.CENTER);
        p.add(body, BorderLayout.CENTER);
        clearCalc();
        return p;
    }

    void clearCalc() {
        if (typeTimer != null) typeTimer.stop();
        calcInput.setText("");
        lastTrace = null;
        if (traceBtn != null) traceBtn.setEnabled(false);
        calcEq.setFont(new Font("SansSerif", Font.BOLD, 20));
        calcEq.setForeground(MUTED);
        calcEq.setText("Your balanced equation will appear here \u2728");
        calcChips.removeAll();
        calcChips.repaint();
        calcModel.setRowCount(0);
        calcSteps.setText(" ");
    }

    void calcMessage(String msg) {
        if (typeTimer != null) typeTimer.stop();
        lastTrace = null;
        if (traceBtn != null) traceBtn.setEnabled(false);
        calcEq.setFont(new Font("SansSerif", Font.BOLD, 15));
        calcEq.setForeground(RED);
        calcEq.setText("<html><div style='text-align:center;width:600px'>" + msg + "</div></html>");
        calcChips.removeAll();
        calcChips.repaint();
        calcModel.setRowCount(0);
        calcSteps.setText(" ");
    }

    void runCalc() { runCalc(true); }

    void runCalc(boolean celebrate) {
        String raw = calcInput.getText().trim();
        if (raw.isEmpty()) { calcMessage("Type an equation first, like <b>H2 + O2 -> H2O</b>"); return; }
        String[][] sides = parseEquation(raw);
        if (sides == null) {
            calcMessage("I couldn't read that. Use the format <b>reactants -> products</b>, for example <b>Fe + O2 -> Fe2O3</b>. "
                + "Elements start with a capital letter (Na, Cl, O).");
            return;
        }
        String[] l = sides[0], r = sides[1];
        int[] c = balance(l, r);
        if (c == null) {
            calcMessage("I couldn't balance that one. Make sure both sides use the same elements and the formulas are correct.");
            return;
        }
        int n = l.length + r.length;
        int[] ones = new int[n];
        Arrays.fill(ones, 1);

        // Coefficient chips
        calcChips.removeAll();
        String[] all = new String[n];
        for (int i = 0; i < n; i++) all[i] = i < l.length ? l[i] : r[i - l.length];
        for (int i = 0; i < n; i++) {
            RoundPanel chip = new RoundPanel(new FlowLayout(FlowLayout.CENTER, 4, 4), RAINBOW[i % RAINBOW.length], 22);
            chip.add(label("<html><b>" + c[i] + "</b> \u00D7 " + sub(all[i]) + "</html>", 14, false, Color.WHITE));
            calcChips.add(chip);
        }
        calcChips.revalidate();
        calcChips.repaint();

        // Atom table
        calcModel.setRowCount(0);
        Set<String> act = groupMode.isSelected() ? activeIons(l, r) : new LinkedHashSet<String>();
        if (!act.isEmpty() && !unitTotals(l, c, 0, act).equals(unitTotals(r, c, l.length, act))) {
            act = new LinkedHashSet<String>();   // groups don't stay intact here, fall back to atoms
        }
        Map<String, Integer> bl = unitTotals(l, ones, 0, act), br = unitTotals(r, ones, l.length, act);
        Map<String, Integer> al = unitTotals(l, c, 0, act), ar = unitTotals(r, c, l.length, act);
        Set<String> els = new LinkedHashSet<>(bl.keySet());
        els.addAll(br.keySet());
        for (String el : els) {
            String shown = act.contains(el) ? "<html>" + sub(el) + " <i>(group)</i></html>" : el;
            calcModel.addRow(new Object[]{shown,
                bl.getOrDefault(el, 0) + "  \u2192  " + br.getOrDefault(el, 0),
                al.getOrDefault(el, 0) + "  \u2192  " + ar.getOrDefault(el, 0),
                Objects.equals(al.get(el), ar.get(el)) ? "\u2714" : "\u2716",
                addUp(el, l, r, c, act)});
        }
        lastTrace = gMethodTrace(l, r, act, c);
        lastTraceEq = formatBalanced(l, r, c);
        traceBtn.setEnabled(true);
        List<String> parts = new ArrayList<>();
        for (String el : els) parts.add(act.contains(el) ? sub(el) + " (group)" : el);

        boolean already = Arrays.stream(c).allMatch(v -> v == 1) && isBalanced(l, r, ones);
        calcSteps.setText("<html><div style='width:780px'><b>How it was solved:</b> (1) Found the "
            + (act.isEmpty() ? "elements" : "elements and polyatomic groups") + ": " + String.join(", ", parts)
            + ". (2) Counted each one with every coefficient = 1"
            + (already ? " \u2014 it was already balanced!" : " \u2014 the sides didn't match.")
            + " (3) Where one side had fewer, more copies were added until both sides matched, giving the smallest whole numbers. "
            + "(4) Rechecked: everything matches \u2714"
            + (act.isEmpty() ? "" : "<br><b>Groups kept together:</b> a group that appears on both sides (like SO<sub>4</sub> or OH) is counted as <b>one unit</b>, not split into atoms.")
            + "</div></html>");

        calcEq.setFont(new Font("SansSerif", Font.BOLD, 28));
        calcEq.setForeground(PURPLE);
        typewrite(formatBalanced(l, r, c));
        if (celebrate) { confetti.burst(); Sfx.correct(); }
    }

    void typewrite(String full) {
        if (typeTimer != null) typeTimer.stop();
        final int[] n = {0};
        typeTimer = new Timer(28, e -> {
            n[0]++;
            calcEq.setText(html(full.substring(0, Math.min(n[0], full.length()))));
            if (n[0] >= full.length()) ((Timer) e.getSource()).stop();
        });
        typeTimer.start();
    }

    // =====================================================================
    // 7. PROGRESS
    // =====================================================================
    JPanel buildProgress() {
        JPanel p = page("Progress Tracker \uD83D\uDCCA", "Your stars, streaks and skills.");
        RoundPanel top = new RoundPanel(new BorderLayout(24, 0), Color.WHITE, 30);
        top.edge = LINE;
        top.setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel ringWrap = new JPanel(new BorderLayout());
        ringWrap.setOpaque(false);
        ring.setPreferredSize(new Dimension(180, 180));
        ringWrap.add(ring, BorderLayout.CENTER);
        JLabel ol = label("Overall Progress", 12, true, MUTED);
        ol.setHorizontalAlignment(SwingConstants.CENTER);
        ringWrap.add(ol, BorderLayout.SOUTH);
        top.add(ringWrap, BorderLayout.WEST);
        barsPanel.setOpaque(false);
        top.add(barsPanel, BorderLayout.CENTER);

        JPanel recent = new JPanel(new BorderLayout(0, 6));
        recent.setOpaque(false);
        JPanel rh = new JPanel(new BorderLayout());
        rh.setOpaque(false);
        rh.add(label("Recent Activity", 15, true, INK), BorderLayout.WEST);
        JLabel all = label("View All \u203A", 12, true, PURPLE);
        all.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        all.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { show("history"); }
        });
        rh.add(all, BorderLayout.EAST);
        progressRecent.setLayout(new BoxLayout(progressRecent, BoxLayout.Y_AXIS));
        progressRecent.setOpaque(false);
        recent.add(rh, BorderLayout.NORTH);
        recent.add(progressRecent, BorderLayout.CENTER);

        JPanel wrap = new JPanel(new BorderLayout(0, 16));
        wrap.setOpaque(false);
        wrap.add(top, BorderLayout.NORTH);
        wrap.add(recent, BorderLayout.CENTER);
        p.add(wrap, BorderLayout.CENTER);
        return p;
    }

    // =====================================================================
    // 8. PROFILE
    // =====================================================================
    JPanel buildProfile() {
        JPanel p = page("Profile & Settings", null);
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        RoundPanel info = new RoundPanel(new BorderLayout(16, 0), Color.WHITE, 30);
        info.edge = LINE;
        info.setBorder(new EmptyBorder(16, 16, 16, 16));
        avatar.setPreferredSize(new Dimension(84, 84));
        JPanel txt = new JPanel(new GridLayout(0, 1, 0, 2));
        txt.setOpaque(false);
        FunButton edit = new FunButton("Edit Profile", PURPLE, PURPLE, true);
        edit.setBorder(new EmptyBorder(5, 14, 5, 14));
        edit.addActionListener(e -> editProfile());
        JPanel editWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
        editWrap.setOpaque(false);
        editWrap.add(edit);
        txt.add(profileName); txt.add(profileEmail); txt.add(profileStats); txt.add(editWrap);
        info.add(avatar, BorderLayout.WEST);
        info.add(txt, BorderLayout.CENTER);
        info.setAlignmentX(LEFT_ALIGNMENT);
        info.setMaximumSize(new Dimension(Integer.MAX_VALUE, 140));

        RoundPanel list = new RoundPanel(new GridLayout(0, 1), Color.WHITE, 26);
        list.edge = LINE;
        list.setBorder(new EmptyBorder(4, 0, 4, 0));
        list.add(settingRow("\uD83D\uDD12  Change Password", this::changePassword));
        list.add(settingRow("\uD83C\uDFB5  Turn music on / off", this::toggleMusic));
        list.add(settingRow("\uD83C\uDFBC  Upload my own music (from my computer)", this::chooseMusic));
        list.add(settingRow("\u21BA  Go back to the relaxing default music", this::useDefaultMusic));
        list.add(settingRow("\u2753  Help & Quick Tips", () -> show("tips")));
        list.add(settingRow("\u21AA  Log Out", this::logout));
        list.setAlignmentX(LEFT_ALIGNMENT);
        list.setMaximumSize(new Dimension(Integer.MAX_VALUE, 320));

        body.add(info); body.add(Box.createVerticalStrut(16)); body.add(list);
        p.add(body, BorderLayout.CENTER);
        return p;
    }

    JPanel settingRow(String text, Runnable action) {
        JPanel r = new JPanel(new BorderLayout());
        r.setOpaque(false);
        r.setBorder(new EmptyBorder(12, 18, 12, 18));
        r.add(label(text, 14, false, INK), BorderLayout.WEST);
        r.add(label("\u203A", 18, true, PURPLE), BorderLayout.EAST);
        r.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        r.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { action.run(); }
        });
        return r;
    }

    void editProfile() {
        if (currentUser == null) return;
        JTextField nm = new JTextField(store.displayName(currentUser));
        JTextField em = new JTextField(store.email(currentUser));
        int res = JOptionPane.showConfirmDialog(this, new Object[]{"Display name:", nm, "Email:", em},
            "Edit Profile", JOptionPane.OK_CANCEL_OPTION);
        if (res == JOptionPane.OK_OPTION && !nm.getText().trim().isEmpty()) {
            store.updateProfile(currentUser, nm.getText().trim(), em.getText().trim());
            String name = store.displayName(currentUser);
            profileName.setText(name);
            profileEmail.setText(store.email(currentUser));
            homeGreeting.setText("Hello, " + name + "! \uD83D\uDC4B");
            userButton.setText("\uD83D\uDC64 " + name);
            avatar.letter = name.substring(0, 1).toUpperCase();
            avatar.repaint();
        }
    }

    void changePassword() {
        if (currentUser == null) return;
        JPasswordField oldP = new JPasswordField(), newP = new JPasswordField(), newP2 = new JPasswordField();
        int res = JOptionPane.showConfirmDialog(this,
            new Object[]{"Current password:", oldP, "New password (4+ characters):", newP, "Repeat new password:", newP2},
            "Change Password", JOptionPane.OK_CANCEL_OPTION);
        if (res != JOptionPane.OK_OPTION) return;
        String np = new String(newP.getPassword());
        if (store.login(currentUser, new String(oldP.getPassword())) != null) {
            JOptionPane.showMessageDialog(this, "Your current password is wrong.");
        } else if (np.length() < 4) {
            JOptionPane.showMessageDialog(this, "New password must be at least 4 characters.");
        } else if (!np.equals(new String(newP2.getPassword()))) {
            JOptionPane.showMessageDialog(this, "The new passwords don't match.");
        } else {
            store.setPassword(currentUser, np);
            JOptionPane.showMessageDialog(this, "Password changed! \u2714");
        }
    }

    // =====================================================================
    // 9. HISTORY
    // =====================================================================
    JPanel buildHistory() {
        JPanel p = page("Question History \uD83D\uDCDC", "Saved to your account automatically.");
        JPanel tabs = new JPanel(new GridLayout(1, 3, 6, 0));
        tabs.setOpaque(false);
        ButtonGroup g = new ButtonGroup();
        for (String t : new String[]{"All", "Correct", "Incorrect"}) {
            JToggleButton b = new JToggleButton(t, t.equals("All"));
            b.setFocusPainted(false);
            b.setFont(new Font("SansSerif", Font.BOLD, 13));
            b.addActionListener(e -> { historyFilter = t; refreshHistory(); });
            g.add(b);
            tabs.add(b);
        }
        historyModel = new DefaultTableModel(new String[]{"Date", "Equation", "Result", "Action"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(historyModel);
        table.setRowHeight(32);
        table.setShowVerticalLines(false);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setBackground(SOFT);
        table.getTableHeader().setForeground(PURPLE);
        table.getColumnModel().getColumn(1).setPreferredWidth(260);
        table.getColumnModel().getColumn(2).setCellRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, s, f, r, c);
                setForeground("Correct".equals(v) ? GREEN : RED);
                return this;
            }
        });
        table.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, s, f, r, c);
                setForeground(PURPLE);
                return this;
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                int col = table.columnAtPoint(e.getPoint());
                if (row >= 0 && col == 3) showExample(plain(historyModel.getValueAt(row, 1).toString()));
            }
        });
        JPanel wrap = new JPanel(new BorderLayout(0, 8));
        wrap.setOpaque(false);
        wrap.add(tabs, BorderLayout.NORTH);
        wrap.add(new JScrollPane(table), BorderLayout.CENTER);

        FunButton back = new FunButton("\u2190 Back to Practice", PURPLE, PURPLE, true);
        back.addActionListener(e -> show("practice"));
        FunButton clr = new FunButton("\uD83D\uDDD1 Clear History", RED, RED, true);
        clr.addActionListener(e -> {
            int r = JOptionPane.showConfirmDialog(this, "Delete all saved history for this account?", "Clear History", JOptionPane.YES_NO_OPTION);
            if (r == JOptionPane.YES_OPTION) { history.clear(); saveHistory(); refreshAll(); }
        });
        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.add(back, BorderLayout.WEST);
        south.add(clr, BorderLayout.EAST);
        wrap.add(south, BorderLayout.SOUTH);
        p.add(wrap, BorderLayout.CENTER);
        return p;
    }

    // =====================================================================
    // G-METHOD STEPS DIALOG (from the calculator)
    // =====================================================================
    void showTrace() {
        if (lastTrace == null) {
            JOptionPane.showMessageDialog(this, "This one was solved with the calculator's algebra,\n"
                + "so a simple step-by-step trace isn't available. Check the table to see how the counts add up!");
            return;
        }
        JDialog d = new JDialog(this, "G-Method Steps", true);
        StringBuilder sb = new StringBuilder("<html><div style='width:520px'>");
        sb.append("<b>Start:</b> every coefficient is 1.<br><br>");
        for (String s : lastTrace) sb.append(s).append("<br><br>");
        sb.append("<b>Done!</b> Everything matches \u2714<br><span style='font-size:16px;color:#7c3aed'><b>")
          .append(sub(lastTraceEq)).append("</b></span></div></html>");
        JLabel body = label(sb.toString(), 13, false, INK);
        body.setBorder(new EmptyBorder(14, 16, 14, 16));
        JScrollPane sp = new JScrollPane(body);
        sp.setBorder(null);
        sp.setPreferredSize(new Dimension(580, 380));
        FunButton close = new FunButton("Close", PURPLE, PINK, false);
        close.addActionListener(e -> d.dispose());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.CENTER));
        south.setBackground(Color.WHITE);
        south.add(close);
        d.getContentPane().setBackground(Color.WHITE);
        d.add(sp, BorderLayout.CENTER);
        d.add(south, BorderLayout.SOUTH);
        d.pack();
        d.setLocationRelativeTo(this);
        d.setVisible(true);
    }

    // =====================================================================
    // PERIODIC TABLE + GAMES
    // =====================================================================
    JPanel buildPeriodic() {
        JPanel p = page("Periodic Table \u269B", "Explore every element, then play a game to memorize them!");
        tabExplore = new FunButton("\uD83D\uDD0D Explore", PURPLE, PINK, false);
        tabPlay = new FunButton("\uD83C\uDFAE Play Game", TEAL, SKY, true);
        tabExplore.addActionListener(e -> periodicShow("explore"));
        tabPlay.addActionListener(e -> periodicShow("game"));
        JPanel tabs = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        tabs.setOpaque(false);
        tabs.add(tabExplore);
        tabs.add(tabPlay);
        headerRight(p, tabs);
        periodicBody.setOpaque(false);
        periodicBody.add(buildExplore(), "explore");
        periodicBody.add(buildGame(), "game");
        p.add(periodicBody, BorderLayout.CENTER);
        return p;
    }

    void periodicShow(String card) {
        periodicLayout.show(periodicBody, card);
        boolean ex = card.equals("explore");
        styleTab(tabExplore, ex, PURPLE, PINK);
        styleTab(tabPlay, !ex, TEAL, SKY);
    }

    static void styleTab(FunButton b, boolean on, Color c1, Color c2) {
        b.c1 = c1;
        b.c2 = c2;
        b.outline = !on;
        b.setForeground(on ? Color.WHITE : c1);
        b.repaint();
    }

    JPanel buildExplore() {
        JPanel ex = new JPanel(new BorderLayout(0, 8));
        ex.setOpaque(false);

        JCheckBox mem = new JCheckBox("\uD83E\uDDE0 Memory mode \u2014 hide the symbols, guess, then click a box to check yourself");
        mem.setOpaque(false);
        mem.setFont(new Font("SansSerif", Font.BOLD, 12));
        mem.setForeground(PURPLE);
        mem.addActionListener(e -> {
            for (ElementCell c : cells) { c.hidden = mem.isSelected(); c.revealed = false; c.repaint(); }
        });
        ex.add(mem, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(10, 18, 3, 3));
        grid.setOpaque(false);
        ElementCell[][] board = new ElementCell[10][18];
        for (int z = 1; z <= 118; z++) {
            final int zz = z;
            ElementCell cell = new ElementCell(z);
            cell.onClick = () -> { cell.revealed = true; selectElement(zz); };
            cells.add(cell);
            int[] pos = gridPos(z);
            board[pos[0]][pos[1]] = cell;
        }
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 18; c++) {
                if (board[r][c] != null) grid.add(board[r][c]);
                else if (r == 5 && c == 2) grid.add(placeholder("57\u201371", CAT_COLORS[8]));
                else if (r == 6 && c == 2) grid.add(placeholder("89\u2013103", CAT_COLORS[9]));
                else grid.add(new JLabel());
            }
        }
        ex.add(grid, BorderLayout.CENTER);

        infoSym.setFont(new Font("SansSerif", Font.BOLD, 34));
        infoSym.setForeground(INK);
        infoBox.add(infoSym, BorderLayout.CENTER);
        infoBox.setPreferredSize(new Dimension(86, 64));
        RoundPanel info = new RoundPanel(new BorderLayout(14, 0), Color.WHITE, 22);
        info.edge = LINE;
        info.setBorder(new EmptyBorder(8, 12, 8, 12));
        JPanel txt = new JPanel(new GridLayout(0, 1));
        txt.setOpaque(false);
        txt.add(infoName);
        txt.add(infoMeta);
        info.add(infoBox, BorderLayout.WEST);
        info.add(txt, BorderLayout.CENTER);

        JPanel legend = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        legend.setOpaque(false);
        for (int i = 0; i < CAT_NAMES.length; i++) {
            RoundPanel chip = new RoundPanel(new FlowLayout(FlowLayout.CENTER, 6, 1), CAT_COLORS[i], 12);
            chip.add(label(CAT_NAMES[i], 10, true, INK));
            legend.add(chip);
        }
        JPanel south = new JPanel(new BorderLayout(0, 4));
        south.setOpaque(false);
        south.add(info, BorderLayout.CENTER);
        south.add(legend, BorderLayout.SOUTH);
        ex.add(south, BorderLayout.SOUTH);
        return ex;
    }

    JComponent placeholder(String text, Color color) {
        RoundPanel ph = new RoundPanel(new GridBagLayout(), alpha(color, 120), 10);
        ph.add(label(text, 9, true, INK));
        return ph;
    }

    void selectElement(int z) {
        for (ElementCell c : cells) { c.selected = c.z == z; c.repaint(); }
        int cat = catOf(z);
        infoBox.fill = CAT_COLORS[cat];
        infoSym.setText(SYM[z - 1]);
        infoName.setText(NAME[z - 1]);
        int[] pos = gridPos(z);
        String grp = (cat == 8 || cat == 9) ? "f-block" : "Group " + (pos[1] + 1);
        infoMeta.setText("Atomic number " + z + "  \u2022  " + CAT_NAMES[cat] + "  \u2022  Period " + periodOf(z) + ", " + grp);
        infoBox.repaint();
    }

    // ---------- Game ----------
    JPanel buildGame() {
        JPanel g = new JPanel(new BorderLayout(0, 10));
        g.setOpaque(false);

        JPanel set = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        set.setOpaque(false);
        FunButton start = new FunButton("\u25B6 Start Round", PURPLE, PINK, false);
        start.addActionListener(e -> startRound());
        set.add(label("Game:", 13, true, INK));
        set.add(modeBox);
        set.add(label("Level:", 13, true, INK));
        set.add(rangeBox);
        set.add(start);
        set.add(gBest);
        modeBox.addActionListener(e -> updateBest());
        g.add(set, BorderLayout.NORTH);

        RoundPanel card = new RoundPanel(new BorderLayout(0, 10), Color.WHITE, 30);
        card.edge = LINE;
        card.setBorder(new EmptyBorder(16, 22, 16, 22));
        gQuestion.setFont(new Font("SansSerif", Font.PLAIN, 22));
        gQuestion.setForeground(INK);
        gQuestion.setText("<html><div style='text-align:center'><span style='font-size:22px'>Pick a game, then press \u25B6 Start Round!</span>"
            + "<br><span style='font-size:13px;color:gray'>10 questions per round \u2022 click an answer or press A, B, C, D</span></div></html>");
        gFeedback.setFont(new Font("SansSerif", Font.BOLD, 15));

        JPanel choices = new JPanel(new GridLayout(2, 2, 12, 12));
        choices.setOpaque(false);
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            gOpt[i] = new FunButton("", RAINBOW[i], RAINBOW[i], true);
            gOpt[i].setFont(new Font("SansSerif", Font.BOLD, 17));
            gOpt[i].setHorizontalAlignment(SwingConstants.LEFT);
            gOpt[i].setBorder(new EmptyBorder(8, 22, 8, 22));
            gOpt[i].addActionListener(e -> answerChoice(idx));
            choices.add(gOpt[i]);
        }

        gType.setFont(new Font("SansSerif", Font.PLAIN, 24));
        gType.setBorder(new CompoundBorder(new LineBorder(PURPLE, 2, true), new EmptyBorder(8, 12, 8, 12)));
        gType.addActionListener(e -> answerTyped());
        FunButton submit = new FunButton("Submit \u279C", PURPLE, PINK, false);
        submit.addActionListener(e -> answerTyped());
        JPanel typing = new JPanel(new BorderLayout(10, 0));
        typing.setOpaque(false);
        typing.add(gType, BorderLayout.CENTER);
        typing.add(submit, BorderLayout.EAST);
        JPanel typingWrap = new JPanel(new GridBagLayout());
        typingWrap.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1;
        typingWrap.add(typing, gc);

        FunButton again = new FunButton("\uD83D\uDD01 Play Again", TEAL, SKY, false);
        again.addActionListener(e -> startRound());
        JPanel done = new JPanel(new GridBagLayout());
        done.setOpaque(false);
        done.add(again);

        JPanel idle = new JPanel();
        idle.setOpaque(false);
        gAnswer.setOpaque(false);
        gAnswer.add(idle, "idle");
        gAnswer.add(choices, "choices");
        gAnswer.add(typingWrap, "typing");
        gAnswer.add(done, "done");
        gCards.show(gAnswer, "idle");

        for (int i = 0; i < 4; i++) {
            final int idx = i;
            String name = "choose" + i;
            gKeyActs[i] = new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) { answerChoice(idx); }
            };
            gKeyActs[i].setEnabled(false);
            gAnswer.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_A + i, 0), name);
            gAnswer.getActionMap().put(name, gKeyActs[i]);
        }

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        south.add(gAnswer, BorderLayout.CENTER);
        south.add(gFeedback, BorderLayout.SOUTH);
        south.setPreferredSize(new Dimension(0, 190));
        card.add(gStatus, BorderLayout.NORTH);
        card.add(gQuestion, BorderLayout.CENTER);
        card.add(south, BorderLayout.SOUTH);
        g.add(card, BorderLayout.CENTER);
        return g;
    }

    void updateBest() {
        gBest.setText(currentUser == null ? "" : "\u2B50 Best: " + store.best(currentUser, modeBox.getSelectedIndex()) + "/" + ROUND);
    }

    void updateStatus() {
        gStatus.setText("Question " + Math.min(gQ, ROUND) + "/" + ROUND + "   \u2022   Score " + gScore + "   \u2022   \uD83D\uDD25 " + gStreak);
    }

    void startRound() {
        gQ = 0;
        gScore = 0;
        gStreak = 0;
        gActive = true;
        gNext();
    }

    static String big(String small, String bigHtml) {
        return "<html><div style='text-align:center'><span style='font-size:15px;color:#64648c'>" + small
            + "</span><br><span style='font-size:46px;color:#7c3aed'>" + bigHtml + "</span></div></html>";
    }

    String[] buildOptions(String[] pool, int limit, int correct, Random r) {
        List<Integer> idx = new ArrayList<>();
        idx.add(correct);
        while (idx.size() < 4) {
            int c = r.nextInt(limit);
            if (!idx.contains(c)) idx.add(c);
        }
        Collections.shuffle(idx, r);
        String[] out = new String[4];
        for (int i = 0; i < 4; i++) {
            out[i] = pool[idx.get(i)];
            if (idx.get(i) == correct) gCorrectIdx = i;
        }
        return out;
    }

    void styleOpt(int i, int state) {
        FunButton b = gOpt[i];
        if (state == 0) {
            b.c1 = RAINBOW[i];
            b.c2 = RAINBOW[i];
            b.outline = true;
            b.setForeground(RAINBOW[i]);
        } else {
            Color c = state == 1 ? GREEN : RED;
            b.c1 = c;
            b.c2 = c;
            b.outline = false;
            b.setForeground(Color.WHITE);
        }
        b.repaint();
    }

    void gNext() {
        if (gQ >= ROUND) { endRound(); return; }
        gQ++;
        gLocked = false;
        gFeedback.setText(" ");
        int mode = modeBox.getSelectedIndex();
        gModeNow = mode;
        int limit = new int[]{20, 54, 118}[rangeBox.getSelectedIndex()];
        Random r = new Random();
        String prompt;
        String[] opts = null;
        if (mode <= 2) {
            int z = r.nextInt(limit);
            if (mode == 0) {
                prompt = big("What is the name of this element?", SYM[z]);
                opts = buildOptions(NAME, limit, z, r);
            } else if (mode == 1) {
                prompt = big("Which symbol belongs to this element?", NAME[z]);
                opts = buildOptions(SYM, limit, z, r);
            } else {
                prompt = big("Type the name of this element:", SYM[z]);
                gAnswerText = NAME[z];
                gAccept = altNames(NAME[z]);
            }
        } else {
            int k = r.nextInt(ION_LIST.length);
            String[] names = new String[ION_LIST.length], forms = new String[ION_LIST.length];
            for (int i = 0; i < ION_LIST.length; i++) {
                names[i] = ION_LIST[i][1];
                forms[i] = ionHtml(ION_LIST[i]);
            }
            if (mode == 3) {
                prompt = big("What is the name of this polyatomic ion?", ionHtml(ION_LIST[k]));
                opts = buildOptions(names, names.length, k, r);
            } else {
                prompt = big("Which formula belongs to this polyatomic ion?", ION_LIST[k][1]);
                opts = buildOptions(forms, forms.length, k, r);
            }
        }
        gQuestion.setText(prompt);
        for (Action a : gKeyActs) a.setEnabled(mode != 2);
        if (mode == 2) {
            gType.setEnabled(true);
            gType.setText("");
            gCards.show(gAnswer, "typing");
            gType.requestFocusInWindow();
        } else {
            for (int i = 0; i < 4; i++) {
                gOpt[i].setText("<html><b>" + (char) ('A' + i) + ")</b>&nbsp; " + opts[i] + "</html>");
                gOpt[i].setEnabled(true);
                styleOpt(i, 0);
            }
            gCards.show(gAnswer, "choices");
        }
        updateStatus();
    }

    void answerChoice(int i) {
        if (!gActive || gLocked || gModeNow == 2) return;
        gLocked = true;
        boolean ok = i == gCorrectIdx;
        styleOpt(gCorrectIdx, 1);
        if (!ok) styleOpt(i, 2);
        finishAnswer(ok, null);
    }

    void answerTyped() {
        if (!gActive || gLocked || gModeNow != 2) return;
        gLocked = true;
        String guess = norm(gType.getText());
        boolean ok = false;
        for (String a : gAccept) if (norm(a).equals(guess)) ok = true;
        finishAnswer(ok, gAnswerText);
    }

    void finishAnswer(boolean ok, String answer) {
        if (ok) Sfx.correct(); else Sfx.wrong();
        if (ok) {
            gScore++;
            gStreak++;
            gFeedback.setText("<html><span style='color:#16a34a'>\u2714 Correct!"
                + (gStreak >= 3 ? " \uD83D\uDD25 " + gStreak + " in a row!" : "") + "</span></html>");
        } else {
            gStreak = 0;
            gFeedback.setText(answer == null
                ? "<html><span style='color:#e11d48'>\u2716 Not quite \u2014 the correct answer is highlighted.</span></html>"
                : "<html><span style='color:#e11d48'>\u2716 It's <b>" + answer + "</b></span></html>");
        }
        updateStatus();
        Timer t = new Timer(1100, e -> gNext());
        t.setRepeats(false);
        t.start();
    }

    void endRound() {
        gActive = false;
        for (Action a : gKeyActs) a.setEnabled(false);
        int mode = modeBox.getSelectedIndex();
        String msg = gScore >= 9 ? "Element master! \uD83C\uDFC6" : gScore >= 7 ? "Great job! \uD83C\uDF1F"
            : gScore >= 4 ? "Nice try \u2014 keep practicing! \uD83D\uDCAA" : "Every expert started here! \uD83C\uDF31";
        gQuestion.setText("<html><div style='text-align:center'><span style='font-size:18px;color:#64648c'>Round complete!</span><br>"
            + "<span style='font-size:46px;color:#7c3aed'>" + gScore + " / " + ROUND + "</span><br>"
            + "<span style='font-size:16px'>" + msg + "</span></div></html>");
        gFeedback.setText(" ");
        if (currentUser != null && gScore > store.best(currentUser, mode)) {
            store.setBest(currentUser, mode, gScore);
            gFeedback.setText("<html><span style='color:#7c3aed'>\u2B50 New personal best!</span></html>");
        }
        updateBest();
        gCards.show(gAnswer, "done");
        if (gScore >= 7) confetti.burst();
    }

    // =====================================================================
    // CUSTOM MUSIC (player uploads a file from their computer)
    // =====================================================================
    void chooseMusic() {
        if (currentUser == null) return;
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Choose your own music");
        fc.setFileFilter(new FileNameExtensionFilter("Audio files (wav, aiff, au, mp3)",
            "wav", "wave", "aif", "aiff", "au", "mp3"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File src = fc.getSelectedFile();
        try {
            AmbientMusic.pcmFormatFor(src);   // make sure Java can actually read it
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Java can't play that file.\n\n"
                + "WAV, AIFF and AU files work everywhere.\n"
                + "For MP3: convert it to WAV first (free online converters work), then upload the WAV.");
            return;
        }
        try {
            File saved = store.importMusic(currentUser, src);
            store.setMusic(currentUser, saved.getAbsolutePath());
            if (music.isRunning()) music.stop();
            music.customFile = saved;
            music.start();
            refreshMusicButtons();
            JOptionPane.showMessageDialog(this, "Now playing: " + src.getName() + " \uD83C\uDFB6\n"
                + "It loops, and it's saved to your account for next time.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Couldn't play that file: " + ex.getMessage());
            refreshMusicButtons();
        }
    }

    void useDefaultMusic() {
        if (currentUser == null) return;
        store.setMusic(currentUser, "");
        boolean was = music.isRunning();
        if (was) music.stop();
        music.customFile = null;
        if (was) {
            try { music.start(); } catch (Exception ex) { System.err.println("Music error: " + ex.getMessage()); }
        }
        refreshMusicButtons();
        JOptionPane.showMessageDialog(this, "Back to the relaxing built-in music \uD83C\uDFB5");
    }

    void loadAccountMusic() {
        File f = store.musicFile(currentUser);
        if (Objects.equals(f, music.customFile)) return;
        boolean was = music.isRunning();
        if (was) music.stop();
        music.customFile = f;
        if (was) {
            try { music.start(); } catch (Exception ex) { System.err.println("Music error: " + ex.getMessage()); }
        }
        refreshMusicButtons();
    }

    void refreshHistory() {
        if (historyModel == null) return;
        historyModel.setRowCount(0);
        for (String[] h : history) {
            if (historyFilter.equals("All") || historyFilter.equals(h[2]))
                historyModel.addRow(new Object[]{h[0], html(h[1].replace("->", "\u2192")), h[2], "View"});
        }
    }

    // =====================================================================
    // 10. TIPS
    // =====================================================================
    JPanel buildTips() {
        JPanel p = page("Quick Tips \uD83D\uDCA1", "Little tricks that make balancing easy.");
        JPanel list = new JPanel(new GridLayout(0, 1, 0, 12));
        list.setOpaque(false);
        String[][] tips = {
            {"1. Balance the most complex element first.", "Start with elements that appear in only one compound."},
            {"2. Keep the coefficients as small as possible.", "Use the lowest whole numbers."},
            {"3. Double-check your work.", "Make sure the number of atoms is equal on both sides."}
        };
        for (int i = 0; i < tips.length; i++) {
            RoundPanel c = new RoundPanel(new BorderLayout(14, 0), Color.WHITE, 26);
            c.edge = RAINBOW[i];
            c.setBorder(new EmptyBorder(14, 16, 14, 16));
            c.add(label("\uD83D\uDCA1", 28, false, RAINBOW[i]), BorderLayout.WEST);
            JPanel tx = new JPanel(new GridLayout(0, 1));
            tx.setOpaque(false);
            tx.add(label(tips[i][0], 15, true, INK));
            tx.add(label(tips[i][1], 13, false, MUTED));
            c.add(tx, BorderLayout.CENTER);
            list.add(c);
        }
        FunButton more = new FunButton("View More Examples", PURPLE, PINK, false);
        more.addActionListener(e -> showExample(QUESTIONS[new Random().nextInt(QUESTIONS.length)]));
        FunButton calc = new FunButton("\uD83E\uDDEE Open Calculator", TEAL, TEAL, true);
        calc.addActionListener(e -> show("calc"));
        JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        south.setOpaque(false);
        south.add(more); south.add(calc);
        JPanel wrap = new JPanel(new BorderLayout(0, 14));
        wrap.setOpaque(false);
        wrap.add(list, BorderLayout.CENTER);
        wrap.add(south, BorderLayout.SOUTH);
        p.add(wrap, BorderLayout.CENTER);
        return p;
    }

    // =====================================================================
    // 11. EXAMPLE MODAL
    // =====================================================================
    void showExample(String equation) {
        String[] sides = equation.split("->");
        String[] l = splitSpecies(sides[0]);
        String[] r = splitSpecies(sides[1]);
        int[] sol = balance(l, r);

        JDialog d = new JDialog(this, "Example", true);
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(20, 24, 20, 24));
        p.setBackground(Color.WHITE);

        JLabel t = label("Balance the following equation:", 14, true, INK);
        JLabel eq = label(html(equation.replace("->", "\u2192")), 19, false, INK);
        eq.setOpaque(true);
        eq.setBackground(SOFT);
        eq.setHorizontalAlignment(SwingConstants.CENTER);
        eq.setBorder(new EmptyBorder(12, 10, 12, 10));
        eq.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));

        Set<String> act = activeIons(l, r);
        Set<String> els = new LinkedHashSet<>();
        for (String s : l) els.addAll(decompose(s, act).keySet());
        for (String s : r) els.addAll(decompose(s, act).keySet());
        JLabel st = label("<html><b>Steps:</b><br>"
            + "1. Identify the elements" + (act.isEmpty() ? "" : " and polyatomic groups (" + String.join(", ", act) + " stay together)")
            + ": " + String.join(", ", els) + "<br>"
            + "2. Count the atoms on each side.<br>"
            + "3. Add coefficients until every element matches.<br>"
            + "4. Final balanced equation:</html>", 13, false, INK);

        JLabel fin = label(sol == null ? "No small-number solution found." : html(formatBalanced(l, r, sol)), 19, true, PURPLE);
        fin.setOpaque(true);
        fin.setBackground(GREEN_BG);
        fin.setHorizontalAlignment(SwingConstants.CENTER);
        fin.setBorder(new EmptyBorder(12, 10, 12, 10));
        fin.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));

        FunButton close = new FunButton("Close", PURPLE, PINK, false);
        close.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        close.addActionListener(e -> d.dispose());

        for (JComponent c : new JComponent[]{t, eq, st, fin, close}) c.setAlignmentX(LEFT_ALIGNMENT);
        p.add(t); p.add(Box.createVerticalStrut(8)); p.add(eq);
        p.add(Box.createVerticalStrut(12)); p.add(st);
        p.add(Box.createVerticalStrut(8)); p.add(fin);
        p.add(Box.createVerticalStrut(14)); p.add(close);
        d.setContentPane(p);
        d.setSize(460, 400);
        d.setLocationRelativeTo(this);
        d.setVisible(true);
    }

    // =====================================================================
    // Refresh dynamic content
    // =====================================================================
    void refreshAll() {
        refreshHistory();
        long correct = history.stream().filter(h -> h[2].equals("Correct")).count();
        int xp = (int) correct * 10;
        int level = xp / 50 + 1;
        int streak = 0;
        for (String[] h : history) {
            if (h[2].equals("Correct")) streak++; else break;
        }
        statsLabel.setText("\uD83D\uDD25 " + streak + "    \u2B50 " + xp + " XP    Lv " + level);
        int pct = history.isEmpty() ? 0 : (int) Math.round(100.0 * correct / history.size());
        ring.setTarget(pct);
        int accuracy = pct;
        profileStats.setText(history.size() + " answered  \u2022  " + accuracy + "% correct  \u2022  " + xp + " XP  \u2022  Level " + level);

        // Category bars from real history
        barsPanel.removeAll();
        for (int i = 0; i < CATEGORIES.length; i++) {
            int tot = 0, ok = 0;
            for (String[] h : history) {
                if (categoryOf(h[1]).equals(CATEGORIES[i])) { tot++; if (h[2].equals("Correct")) ok++; }
            }
            int v = tot == 0 ? 0 : (int) Math.round(100.0 * ok / tot);
            JPanel row = new JPanel(new BorderLayout(0, 3));
            row.setOpaque(false);
            JPanel t = new JPanel(new BorderLayout());
            t.setOpaque(false);
            t.add(label(CATEGORIES[i], 13, false, INK), BorderLayout.WEST);
            t.add(label(v + "%", 13, true, RAINBOW[i]), BorderLayout.EAST);
            row.add(t, BorderLayout.NORTH);
            row.add(new Bar(v, RAINBOW[i], RAINBOW[(i + 1) % RAINBOW.length]), BorderLayout.CENTER);
            barsPanel.add(row);
        }
        barsPanel.revalidate();
        barsPanel.repaint();

        fillRecent(homeRecent, 3, true);
        fillRecent(progressRecent, 3, false);
    }

    void fillRecent(JPanel target, int count, boolean summary) {
        target.removeAll();
        if (history.isEmpty()) {
            JLabel empty = label("No activity yet \u2014 solve your first equation! \uD83E\uDDEA", 13, false, MUTED);
            empty.setAlignmentX(LEFT_ALIGNMENT);
            target.add(empty);
        }
        for (int i = 0; i < Math.min(count, history.size()); i++) {
            String[] h = history.get(i);
            RoundPanel row = new RoundPanel(new BorderLayout(10, 0), Color.WHITE, 20);
            row.edge = LINE;
            row.setBorder(new EmptyBorder(10, 14, 10, 14));
            boolean ok = h[2].equals("Correct");
            row.add(label(ok ? "\u2714" : "\u2716", 20, true, ok ? GREEN : RED), BorderLayout.WEST);
            String text = "<html>" + sub(h[1].replace("->", "\u2192")) + "<br><span style='color:gray'>"
                + h[2] + " \u2022 " + h[0] + "</span></html>";
            row.add(label(text, 13, false, INK), BorderLayout.CENTER);
            if (summary) {
                FunButton v = new FunButton("View Details", PURPLE, PURPLE, true);
                v.setBorder(new EmptyBorder(5, 12, 5, 12));
                v.addActionListener(e -> show("history"));
                row.add(v, BorderLayout.EAST);
            }
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));
            target.add(row);
            target.add(Box.createVerticalStrut(6));
        }
        target.revalidate();
        target.repaint();
    }

    // =====================================================================
    // Chemistry helpers
    // =====================================================================
    static String[] splitSpecies(String side) {
        String[] parts = side.trim().split("\\s*\\+\\s*");
        for (int i = 0; i < parts.length; i++) parts[i] = parts[i].trim();
        return parts;
    }

    /** Counts atoms in a formula such as Al2(SO4)3. */
    static Map<String, Integer> atoms(String f) {
        Deque<Map<String, Integer>> st = new ArrayDeque<>();
        st.push(new LinkedHashMap<>());
        int i = 0;
        while (i < f.length()) {
            char c = f.charAt(i);
            if (c == '(') {
                st.push(new LinkedHashMap<>());
                i++;
            } else if (c == ')') {
                i++;
                int n = 0;
                while (i < f.length() && Character.isDigit(f.charAt(i))) { n = n * 10 + (f.charAt(i) - '0'); i++; }
                if (n == 0) n = 1;
                Map<String, Integer> top = st.pop();
                if (st.isEmpty()) st.push(new LinkedHashMap<>());
                for (Map.Entry<String, Integer> e : top.entrySet())
                    st.peek().merge(e.getKey(), e.getValue() * n, Integer::sum);
            } else if (Character.isUpperCase(c)) {
                int j = i + 1;
                while (j < f.length() && Character.isLowerCase(f.charAt(j))) j++;
                String el = f.substring(i, j);
                i = j;
                int n = 0;
                while (i < f.length() && Character.isDigit(f.charAt(i))) { n = n * 10 + (f.charAt(i) - '0'); i++; }
                if (n == 0) n = 1;
                st.peek().merge(el, n, Integer::sum);
            } else {
                i++;
            }
        }
        return st.peekLast();
    }

    /** Total atoms of each element for one side, given coefficients c (species start at offset off). */
    static Map<String, Integer> totals(String[] species, int[] c, int off) {
        Map<String, Integer> t = new LinkedHashMap<>();
        for (int i = 0; i < species.length; i++)
            for (Map.Entry<String, Integer> e : atoms(species[i]).entrySet())
                t.merge(e.getKey(), e.getValue() * c[off + i], Integer::sum);
        return t;
    }

    static boolean isBalanced(String[] l, String[] r, int[] c) {
        return totals(l, c, 0).equals(totals(r, c, l.length));
    }

    static String mismatch(String[] l, String[] r, int[] c) {
        Map<String, Integer> L = totals(l, c, 0), R = totals(r, c, l.length);
        Set<String> els = new LinkedHashSet<>(L.keySet());
        els.addAll(R.keySet());
        for (String el : els) {
            int a = L.getOrDefault(el, 0), b = R.getOrDefault(el, 0);
            if (a != b) return "with your numbers, " + el + " has " + a + " atoms on the left but " + b + " on the right.";
        }
        return null;
    }

    // ---------- Polyatomic ions (kept together as one unit) ----------
    static final String[][] ION_LIST = {
        {"SO4", "Sulfate", "2-"}, {"SO3", "Sulfite", "2-"}, {"OH", "Hydroxide", "1-"}, {"NO3", "Nitrate", "1-"},
        {"NO2", "Nitrite", "1-"}, {"CO3", "Carbonate", "2-"}, {"HCO3", "Bicarbonate", "1-"}, {"PO4", "Phosphate", "3-"},
        {"ClO3", "Chlorate", "1-"}, {"ClO", "Hypochlorite", "1-"}, {"CH3COO", "Acetate", "1-"}, {"CN", "Cyanide", "1-"},
        {"MnO4", "Permanganate", "1-"}, {"NH4", "Ammonium", "1+"}
    };
    static final List<String> ION_FORMULAS = new ArrayList<>();   // longest first
    static {
        List<String> tmp = new ArrayList<>();
        for (String[] ion : ION_LIST) tmp.add(ion[0]);
        tmp.sort((p, q) -> q.length() - p.length());
        ION_FORMULAS.addAll(tmp);
    }

    /**
     * Splits a formula into elements and (active) polyatomic groups,
     * e.g. Al2(SO4)3 -> {Al=2, SO4=3}; NaOH -> {Na=1, OH=1}.
     */
    static Map<String, Integer> decompose(String f, Set<String> active) {
        Map<String, Integer> ions = new LinkedHashMap<>();
        String rest = f;
        boolean other = false;
        for (String ion : ION_FORMULAS) {          // groups written in brackets, e.g. (SO4)3
            if (!active.contains(ion)) continue;
            Matcher m = Pattern.compile("\\(" + Pattern.quote(ion) + "\\)(\\d*)").matcher(rest);
            StringBuffer sb = new StringBuffer();
            int total = 0;
            while (m.find()) {
                total += m.group(1).isEmpty() ? 1 : Integer.parseInt(m.group(1));
                m.appendReplacement(sb, "");
            }
            m.appendTail(sb);
            if (total > 0) {
                ions.merge(ion, total, Integer::sum);
                rest = sb.toString();
                other = true;
            }
        }
        for (String ion : ION_FORMULAS) {          // groups at the end (or start) of a formula, e.g. Na2SO4, NH4Cl
            if (!active.contains(ion)) continue;
            boolean room = rest.length() > ion.length() || other;
            if (rest.endsWith(ion) && room) {
                ions.merge(ion, 1, Integer::sum);
                rest = rest.substring(0, rest.length() - ion.length());
                other = true;
            } else if ((ion.equals("NH4") || ion.equals("CH3COO")) && rest.startsWith(ion) && room) {
                ions.merge(ion, 1, Integer::sum);
                rest = rest.substring(ion.length());
                other = true;
            }
        }
        Map<String, Integer> out = new LinkedHashMap<>();
        if (!rest.isEmpty()) out.putAll(atoms(rest));
        out.putAll(ions);
        return out;
    }

    /** A group is kept together only if it shows up on BOTH sides of the equation. */
    static Set<String> activeIons(String[] l, String[] r) {
        Set<String> act = new LinkedHashSet<>();
        for (String ion : ION_FORMULAS) {
            Set<String> only = Collections.singleton(ion);
            boolean inL = false, inR = false;
            for (String f : l) if (decompose(f, only).containsKey(ion)) inL = true;
            for (String f : r) if (decompose(f, only).containsKey(ion)) inR = true;
            if (inL && inR) act.add(ion);
        }
        return act;
    }

    static Map<String, Integer> unitTotals(String[] species, int[] c, int off, Set<String> act) {
        Map<String, Integer> t = new LinkedHashMap<>();
        for (int i = 0; i < species.length; i++)
            for (Map.Entry<String, Integer> e : decompose(species[i], act).entrySet())
                t.merge(e.getKey(), e.getValue() * c[off + i], Integer::sum);
        return t;
    }

    static String sideSum(String key, String[] sp, int[] c, int off, Set<String> act) {
        List<String> terms = new ArrayList<>();
        int total = 0;
        for (int i = 0; i < sp.length; i++) {
            int n = decompose(sp[i], act).getOrDefault(key, 0);
            if (n > 0) {
                terms.add(c[off + i] + "\u00D7" + n);
                total += c[off + i] * n;
            }
        }
        return String.join(" + ", terms) + " = " + total;
    }

    static String addUp(String key, String[] l, String[] r, int[] c, Set<String> act) {
        return "L: " + sideSum(key, l, c, 0, act) + "     R: " + sideSum(key, r, c, l.length, act);
    }

    /**
     * The G-Method written out: pick something unbalanced, find the side with fewer,
     * and add one more copy of a compound on that side. Returns null if this simple
     * procedure doesn't land on the same answer as the solver.
     */
    static List<String> gMethodTrace(String[] l, String[] r, Set<String> act, int[] target) {
        int n = l.length + r.length;
        int[] c = new int[n];
        Arrays.fill(c, 1);
        List<String> steps = new ArrayList<>();
        for (int guard = 0; guard < 150; guard++) {
            Map<String, Integer> L = unitTotals(l, c, 0, act), R = unitTotals(r, c, l.length, act);
            Set<String> keys = new LinkedHashSet<>(L.keySet());
            keys.addAll(R.keySet());
            String bad = null;
            for (String k : keys) {
                if (!Objects.equals(L.getOrDefault(k, 0), R.getOrDefault(k, 0))) { bad = k; break; }
            }
            if (bad == null) {
                return Arrays.equals(c, target) ? steps : null;
            }
            int a = L.getOrDefault(bad, 0), b = R.getOrDefault(bad, 0);
            boolean addLeft = a < b;
            String[] side = addLeft ? l : r;
            int off = addLeft ? 0 : l.length;
            int pick = -1;
            for (int i = 0; i < side.length; i++) {
                if (decompose(side[i], act).getOrDefault(bad, 0) > 0) { pick = off + i; break; }
            }
            if (pick < 0) return null;
            c[pick]++;
            String keyLabel = act.contains(bad) ? sub(bad) + " (group)" : bad;
            steps.add("<b>Step " + (steps.size() + 1) + ":</b> " + keyLabel + " has " + a + " on the left but " + b
                + " on the right \u2192 the " + (addLeft ? "left" : "right") + " side has fewer, so add another <b>"
                + sub(side[pick - off]) + "</b> (now " + c[pick] + "\u00D7).");
        }
        return null;
    }

    // ---------- Periodic table data ----------
    static final String[] EL = (
        "H:Hydrogen,He:Helium,Li:Lithium,Be:Beryllium,B:Boron,C:Carbon,N:Nitrogen,O:Oxygen,F:Fluorine,Ne:Neon,"
      + "Na:Sodium,Mg:Magnesium,Al:Aluminum,Si:Silicon,P:Phosphorus,S:Sulfur,Cl:Chlorine,Ar:Argon,K:Potassium,Ca:Calcium,"
      + "Sc:Scandium,Ti:Titanium,V:Vanadium,Cr:Chromium,Mn:Manganese,Fe:Iron,Co:Cobalt,Ni:Nickel,Cu:Copper,Zn:Zinc,"
      + "Ga:Gallium,Ge:Germanium,As:Arsenic,Se:Selenium,Br:Bromine,Kr:Krypton,Rb:Rubidium,Sr:Strontium,Y:Yttrium,Zr:Zirconium,"
      + "Nb:Niobium,Mo:Molybdenum,Tc:Technetium,Ru:Ruthenium,Rh:Rhodium,Pd:Palladium,Ag:Silver,Cd:Cadmium,In:Indium,Sn:Tin,"
      + "Sb:Antimony,Te:Tellurium,I:Iodine,Xe:Xenon,Cs:Cesium,Ba:Barium,La:Lanthanum,Ce:Cerium,Pr:Praseodymium,Nd:Neodymium,"
      + "Pm:Promethium,Sm:Samarium,Eu:Europium,Gd:Gadolinium,Tb:Terbium,Dy:Dysprosium,Ho:Holmium,Er:Erbium,Tm:Thulium,Yb:Ytterbium,"
      + "Lu:Lutetium,Hf:Hafnium,Ta:Tantalum,W:Tungsten,Re:Rhenium,Os:Osmium,Ir:Iridium,Pt:Platinum,Au:Gold,Hg:Mercury,"
      + "Tl:Thallium,Pb:Lead,Bi:Bismuth,Po:Polonium,At:Astatine,Rn:Radon,Fr:Francium,Ra:Radium,Ac:Actinium,Th:Thorium,"
      + "Pa:Protactinium,U:Uranium,Np:Neptunium,Pu:Plutonium,Am:Americium,Cm:Curium,Bk:Berkelium,Cf:Californium,Es:Einsteinium,Fm:Fermium,"
      + "Md:Mendelevium,No:Nobelium,Lr:Lawrencium,Rf:Rutherfordium,Db:Dubnium,Sg:Seaborgium,Bh:Bohrium,Hs:Hassium,Mt:Meitnerium,Ds:Darmstadtium,"
      + "Rg:Roentgenium,Cn:Copernicium,Nh:Nihonium,Fl:Flerovium,Mc:Moscovium,Lv:Livermorium,Ts:Tennessine,Og:Oganesson"
    ).split(",");
    static final String[] SYM = new String[118], NAME = new String[118];
    static {
        for (int i = 0; i < 118; i++) {
            String[] pr = EL[i].split(":");
            SYM[i] = pr[0];
            NAME[i] = pr[1];
        }
    }
    static final String[] CAT_NAMES = {"Alkali metal", "Alkaline earth metal", "Transition metal", "Post-transition metal",
        "Metalloid", "Nonmetal", "Halogen", "Noble gas", "Lanthanide", "Actinide"};
    static final Color[] CAT_COLORS = {
        new Color(252, 165, 165), new Color(253, 186, 116), new Color(147, 197, 253), new Color(153, 246, 228),
        new Color(216, 180, 254), new Color(134, 239, 172), new Color(253, 224, 71), new Color(249, 168, 212),
        new Color(165, 180, 252), new Color(203, 213, 225)};

    static String nameOf(String sym) {
        for (int i = 0; i < SYM.length; i++) if (SYM[i].equals(sym)) return NAME[i];
        return sym;
    }

    static int catOf(int z) {
        switch (z) {
            case 3: case 11: case 19: case 37: case 55: case 87: return 0;
            case 4: case 12: case 20: case 38: case 56: case 88: return 1;
            case 5: case 14: case 32: case 33: case 51: case 52: case 84: return 4;
            case 1: case 6: case 7: case 8: case 15: case 16: case 34: return 5;
            case 9: case 17: case 35: case 53: case 85: case 117: return 6;
            case 2: case 10: case 18: case 36: case 54: case 86: case 118: return 7;
            case 13: case 31: case 49: case 50: case 81: case 82: case 83: case 113: case 114: case 115: case 116: return 3;
            default: break;
        }
        if (z >= 57 && z <= 71) return 8;
        if (z >= 89 && z <= 103) return 9;
        return 2;
    }

    static int periodOf(int z) {
        if (z <= 2) return 1;
        if (z <= 10) return 2;
        if (z <= 18) return 3;
        if (z <= 36) return 4;
        if (z <= 54) return 5;
        if (z <= 86) return 6;
        return 7;
    }

    /** {row, col} on a 10 x 18 grid (row 7 is a spacer, rows 8-9 hold the lanthanides and actinides). */
    static int[] gridPos(int z) {
        if (z == 1) return new int[]{0, 0};
        if (z == 2) return new int[]{0, 17};
        if (z <= 4) return new int[]{1, z - 3};
        if (z <= 10) return new int[]{1, z - 5 + 12};
        if (z <= 12) return new int[]{2, z - 11};
        if (z <= 18) return new int[]{2, z - 13 + 12};
        if (z <= 36) return new int[]{3, z - 19};
        if (z <= 54) return new int[]{4, z - 37};
        if (z <= 56) return new int[]{5, z - 55};
        if (z <= 71) return new int[]{8, z - 57 + 2};
        if (z <= 86) return new int[]{5, z - 72 + 3};
        if (z <= 88) return new int[]{6, z - 87};
        if (z <= 103) return new int[]{9, z - 89 + 2};
        return new int[]{6, z - 104 + 3};
    }

    static String chargeText(String c) {
        return c.startsWith("1") ? c.substring(1) : c;
    }

    static String ionHtml(String[] ion) {
        return sub(ion[0]) + "<sup>" + chargeText(ion[2]) + "</sup>";
    }

    static String norm(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
    }

    static String[] altNames(String n) {
        switch (n) {
            case "Aluminum": return new String[]{n, "Aluminium"};
            case "Cesium": return new String[]{n, "Caesium"};
            case "Sulfur": return new String[]{n, "Sulphur"};
            default: return new String[]{n};
        }
    }

    static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a)));
    }

    /** Exact fraction used by the balancing solver. */
    static final class Frac {
        final long n, d;
        Frac(long num, long den) {
            if (den < 0) { num = -num; den = -den; }
            long g = gcd(Math.abs(num), den);
            if (g > 1) { num /= g; den /= g; }
            this.n = num;
            this.d = den;
        }
        Frac add(Frac o) { return new Frac(n * o.d + o.n * d, d * o.d); }
        Frac sub(Frac o) { return new Frac(n * o.d - o.n * d, d * o.d); }
        Frac mul(Frac o) { return new Frac(n * o.n, d * o.d); }
        Frac div(Frac o) { return new Frac(n * o.d, d * o.n); }
        Frac neg() { return new Frac(-n, d); }
    }

    static long gcd(long a, long b) {
        while (b != 0) { long t = a % b; a = b; b = t; }
        return a;
    }

    /**
     * Balances an equation by solving the atom-conservation equations (exact fractions,
     * Gaussian elimination). Returns the smallest whole-number coefficients, or null.
     */
    static int[] balance(String[] l, String[] r) {
        int cols = l.length + r.length;
        if (l.length == 0 || r.length == 0) return null;
        List<Map<String, Integer>> maps = new ArrayList<>();
        Set<String> elSet = new LinkedHashSet<>();
        for (String s : l) { Map<String, Integer> m = atoms(s); maps.add(m); elSet.addAll(m.keySet()); }
        for (String s : r) { Map<String, Integer> m = atoms(s); maps.add(m); elSet.addAll(m.keySet()); }
        List<String> els = new ArrayList<>(elSet);
        int rows = els.size();
        if (rows == 0) return null;

        Frac[][] m = new Frac[rows][cols];
        for (int i = 0; i < rows; i++)
            for (int j = 0; j < cols; j++) {
                int cnt = maps.get(j).getOrDefault(els.get(i), 0);
                m[i][j] = new Frac(j < l.length ? cnt : -cnt, 1);
            }

        int[] pivotCol = new int[rows];
        boolean[] isPivot = new boolean[cols];
        int pr = 0;
        for (int c = 0; c < cols && pr < rows; c++) {
            int sel = -1;
            for (int i = pr; i < rows; i++) if (m[i][c].n != 0) { sel = i; break; }
            if (sel < 0) continue;
            Frac[] tmp = m[sel]; m[sel] = m[pr]; m[pr] = tmp;
            Frac pv = m[pr][c];
            for (int j = 0; j < cols; j++) m[pr][j] = m[pr][j].div(pv);
            for (int i = 0; i < rows; i++) {
                if (i != pr && m[i][c].n != 0) {
                    Frac f = m[i][c];
                    for (int j = 0; j < cols; j++) m[i][j] = m[i][j].sub(f.mul(m[pr][j]));
                }
            }
            isPivot[c] = true;
            pivotCol[pr] = c;
            pr++;
        }
        List<Integer> free = new ArrayList<>();
        for (int c = 0; c < cols; c++) if (!isPivot[c]) free.add(c);
        if (free.size() != 1) return null;
        int fc = free.get(0);

        Frac[] x = new Frac[cols];
        for (int j = 0; j < cols; j++) x[j] = new Frac(0, 1);
        x[fc] = new Frac(1, 1);
        for (int i = 0; i < pr; i++) x[pivotCol[i]] = m[i][fc].neg();

        long lcm = 1;
        for (Frac f : x) lcm = lcm / gcd(lcm, f.d) * f.d;
        long[] v = new long[cols];
        for (int j = 0; j < cols; j++) v[j] = x[j].n * (lcm / x[j].d);
        long g = 0;
        for (long a : v) g = gcd(g, Math.abs(a));
        if (g == 0) return null;
        boolean allPos = true, allNeg = true;
        for (long a : v) {
            if (a <= 0) allPos = false;
            if (a >= 0) allNeg = false;
        }
        if (!allPos && !allNeg) return null;
        int[] res = new int[cols];
        for (int j = 0; j < cols; j++) {
            long val = Math.abs(v[j]) / g;
            if (val > 1000) return null;
            res[j] = (int) val;
        }
        return res;
    }

    /** Parses text typed in the calculator into {reactants, products}, or null if invalid. */
    static String[][] parseEquation(String raw) {
        String subs = "\u2080\u2081\u2082\u2083\u2084\u2085\u2086\u2087\u2088\u2089";
        StringBuilder sb = new StringBuilder();
        for (char ch : raw.toCharArray()) {
            int idx = subs.indexOf(ch);
            sb.append(idx >= 0 ? (char) ('0' + idx) : ch);
        }
        String s = sb.toString().replace("\u2192", "->").replace("=>", "->").replace("-->", "->");
        if (!s.contains("->")) s = s.replace("=", "->");
        String[] sides = s.split("->");
        if (sides.length != 2) return null;
        String[] l = cleanSpecies(sides[0]), r = cleanSpecies(sides[1]);
        if (l == null || r == null) return null;
        return new String[][]{l, r};
    }

    static String[] cleanSpecies(String side) {
        String[] parts = side.trim().split("\\s*\\+\\s*");
        for (int i = 0; i < parts.length; i++) {
            String f = parts[i].replaceAll("\\s+", "").replaceFirst("^\\d+", "");
            if (!f.matches("(?:[A-Z][a-z]?\\d*|\\((?:[A-Z][a-z]?\\d*)+\\)\\d*)+")) return null;
            parts[i] = f;
        }
        return parts;
    }

    static String formatBalanced(String[] l, String[] r, int[] c) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < l.length; i++) {
            if (i > 0) sb.append(" + ");
            sb.append(c[i] == 1 ? "" : String.valueOf(c[i])).append(l[i]);
        }
        sb.append(" \u2192 ");
        for (int i = 0; i < r.length; i++) {
            if (i > 0) sb.append(" + ");
            sb.append(c[l.length + i] == 1 ? "" : String.valueOf(c[l.length + i])).append(r[i]);
        }
        return sb.toString();
    }

    static String categoryOf(String eq) {
        String[] s = eq.split("->");
        if (s.length != 2) return "Combination";
        String[] l = splitSpecies(s[0]), r = splitSpecies(s[1]);
        if (Arrays.asList(l).contains("O2") && Arrays.asList(r).contains("CO2")) return "Combustion";
        if (l.length == 1) return "Decomposition";
        if (r.length == 1) return "Combination";
        for (String f : l) if (atoms(f).size() == 1 && !f.contains("(")) return "Single Displacement";
        return "Double Displacement";
    }

    // =====================================================================
    // Text / UI helpers
    // =====================================================================
    /** Digits after a letter or ")" become subscripts; leading coefficients stay normal. */
    static String sub(String f) {
        return f.replaceAll("(?<=[A-Za-z)])(\\d+)", "<sub>$1</sub>");
    }

    static String html(String f) {
        return "<html>" + sub(f) + "</html>";
    }

    static String plain(String htmlText) {
        return htmlText.replaceAll("<[^>]+>", "").replace("\u2192", "->");
    }

    static JLabel label(String text, int size, boolean bold, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, size));
        l.setForeground(color);
        return l;
    }

    static Border titled(String placeholder) {
        TitledBorder tb = BorderFactory.createTitledBorder(new LineBorder(LINE, 2, true), placeholder);
        tb.setTitleColor(PURPLE);
        tb.setTitleFont(new Font("SansSerif", Font.BOLD, 11));
        return new CompoundBorder(tb, new EmptyBorder(2, 6, 4, 6));
    }

    static JPanel page(String title, String subtitle) {
        return pageWith(label(title, 26, true, INK), subtitle);
    }

    static JPanel pageWith(JLabel titleLbl, String subtitle) {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(22, 28, 22, 28));
        JPanel head = new JPanel(new GridLayout(0, 1));
        head.setOpaque(false);
        head.add(titleLbl);
        if (subtitle != null) head.add(label(subtitle, 13, false, MUTED));
        p.add(head, BorderLayout.NORTH);
        return p;
    }

    /** Puts a component at the right end of a page's header row. */
    static void headerRight(JPanel p, JComponent right) {
        BorderLayout bl = (BorderLayout) p.getLayout();
        Component north = bl.getLayoutComponent(BorderLayout.NORTH);
        p.remove(north);
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.add(north, BorderLayout.CENTER);
        row.add(right, BorderLayout.EAST);
        p.add(row, BorderLayout.NORTH);
    }

    static Color mix(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return new Color(
            (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
            (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
            (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t),
            (int) (a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t));
    }

    static void smooth(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    // =====================================================================
    // Custom components
    // =====================================================================

    /** Rounded, gradient button with a smooth hover animation. */
    static class FunButton extends JButton {
        Color c1, c2;
        boolean outline;
        Color outlineFill = Color.WHITE;
        float hover = 0f, target = 0f;
        boolean pressed;
        Timer anim;

        FunButton(String text, Color c1, Color c2, boolean outline) {
            super(text);
            this.c1 = c1;
            this.c2 = c2;
            this.outline = outline;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setForeground(outline ? c1 : Color.WHITE);
            setFont(new Font("SansSerif", Font.BOLD, 13));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(9, 18, 9, 18));
            anim = new Timer(15, e -> {
                hover += (target - hover) * 0.3f;
                if (Math.abs(target - hover) < 0.02f) {
                    hover = target;
                    ((Timer) e.getSource()).stop();
                }
                repaint();
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { target = 1f; anim.start(); }
                @Override public void mouseExited(MouseEvent e) { target = 0f; anim.start(); }
                @Override public void mousePressed(MouseEvent e) { pressed = true; repaint(); }
                @Override public void mouseReleased(MouseEvent e) { pressed = false; repaint(); }
            });
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            int w = getWidth(), h = getHeight();
            if (pressed) g2.translate(0, 1);
            if (!isEnabled()) g2.setComposite(AlphaComposite.SrcOver.derive(0.45f));
            if (outline) {
                if (outlineFill != null) {
                    g2.setColor(mix(outlineFill, c1, 0.14f * hover));
                    g2.fillRoundRect(0, 0, w - 1, h - 1, h, h);
                } else {
                    g2.setColor(new Color(255, 255, 255, (int) (50 * hover)));
                    g2.fillRoundRect(0, 0, w - 1, h - 1, h, h);
                }
                g2.setColor(c1);
                g2.setStroke(new BasicStroke(1.6f));
                g2.drawRoundRect(0, 0, w - 2, h - 2, h, h);
            } else {
                Color a = mix(c1, Color.WHITE, 0.18f * hover);
                Color b = mix(c2, Color.WHITE, 0.18f * hover);
                g2.setPaint(new GradientPaint(0, 0, a, w, 0, b));
                g2.fillRoundRect(0, 0, w - 1, h - 1, h, h);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Sidebar button with a soft highlight. */
    static class NavButton extends JButton {
        boolean active, hov;

        NavButton(String text) {
            super(text);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setForeground(Color.WHITE);
            setHorizontalAlignment(SwingConstants.LEFT);
            setFont(new Font("SansSerif", Font.BOLD, 14));
            setBorder(new EmptyBorder(11, 26, 11, 10));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hov = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hov = false; repaint(); }
            });
        }

        void setActive(boolean a) { active = a; repaint(); }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            if (active) {
                g2.setColor(new Color(255, 255, 255, 80));
                g2.fillRoundRect(10, 2, getWidth() - 20, getHeight() - 4, 28, 28);
            } else if (hov) {
                g2.setColor(new Color(255, 255, 255, 36));
                g2.fillRoundRect(10, 2, getWidth() - 20, getHeight() - 4, 28, 28);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    static class RoundPanel extends JPanel {
        Color fill, edge;
        int arc;

        RoundPanel(LayoutManager lm, Color fill, int arc) {
            super(lm);
            this.fill = fill;
            this.arc = arc;
            setOpaque(false);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            if (fill != null) {
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            }
            if (edge != null) {
                g2.setColor(edge);
                g2.setStroke(new BasicStroke(1.6f));
                g2.drawRoundRect(0, 0, getWidth() - 2, getHeight() - 2, arc, arc);
            }
            g2.dispose();
        }
    }

    static class GradientPanel extends JPanel {
        final Color a, b;
        final boolean vertical;

        GradientPanel(Color a, Color b, boolean vertical) {
            this.a = a;
            this.b = b;
            this.vertical = vertical;
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setPaint(new GradientPaint(0, 0, a, vertical ? 0 : getWidth(), vertical ? getHeight() : 0, b));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
        }
    }

    /** Gradient background with slowly floating bubbles. */
    static class BubblePanel extends JPanel {
        final Color a, b;
        final float[] x = new float[22], y = new float[22], r = new float[22], sp = new float[22];
        final FloatingSymbols fs = new FloatingSymbols(12);
        final Random rnd = new Random();

        BubblePanel(Color a, Color b) {
            super(new GridBagLayout());
            this.a = a;
            this.b = b;
            for (int i = 0; i < x.length; i++) respawn(i, true);
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    if (fs.click(e.getX(), e.getY(), getWidth(), getHeight())) repaint();
                }
                @Override public void mouseExited(MouseEvent e) { fs.mx = -1000; fs.my = -1000; }
            });
            addMouseMotionListener(new MouseMotionAdapter() {
                @Override public void mouseMoved(MouseEvent e) { fs.mx = e.getX(); fs.my = e.getY(); }
            });
            new Timer(33, e -> {
                if (!isShowing()) return;
                fs.update(getWidth(), getHeight());
                for (int i = 0; i < x.length; i++) {
                    y[i] -= sp[i];
                    if (y[i] < -0.12f) respawn(i, false);
                }
                repaint();
            }).start();
        }

        void respawn(int i, boolean anywhere) {
            x[i] = rnd.nextFloat();
            y[i] = anywhere ? rnd.nextFloat() : 1.1f;
            r[i] = 8 + rnd.nextFloat() * 36;
            sp[i] = 0.0008f + rnd.nextFloat() * 0.0028f;
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            g2.setPaint(new GradientPaint(0, 0, a, getWidth(), getHeight(), b));
            g2.fillRect(0, 0, getWidth(), getHeight());
            for (int i = 0; i < x.length; i++) {
                int d = (int) (r[i] * 2);
                int px = (int) (x[i] * getWidth()) - d / 2;
                int py = (int) (y[i] * getHeight()) - d / 2;
                g2.setColor(new Color(255, 255, 255, 40));
                g2.fillOval(px, py, d, d);
                g2.setColor(new Color(255, 255, 255, 90));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawOval(px, py, d, d);
                g2.setColor(new Color(255, 255, 255, 120));
                g2.fillOval(px + d / 5, py + d / 5, Math.max(3, d / 6), Math.max(3, d / 6));
            }
            fs.paint(g2, getWidth(), getHeight(), true);
            g2.dispose();
        }
    }

    /** Bobbing flask with bubbles. */
    static class FlaskIcon extends JComponent {
        float phase = 0;

        FlaskIcon(int w, int h) {
            setPreferredSize(new Dimension(w, h));
            setMaximumSize(new Dimension(w, h));
            new Timer(33, e -> {
                if (isShowing()) { phase += 0.07f; repaint(); }
            }).start();
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            int w = getWidth(), h = getHeight() - 12;
            g2.translate(0, 6 + Math.sin(phase) * 5);
            int neckW = w / 4, neckX = (w - neckW) / 2;
            Polygon body = new Polygon(
                new int[]{neckX, neckX + neckW, w - 6, 6},
                new int[]{h / 3, h / 3, h - 4, h - 4}, 4);
            Shape old = g2.getClip();
            g2.clip(body);
            g2.setPaint(new GradientPaint(0, h / 2, PINK, 0, h, ORANGE));
            g2.fillRect(0, (int) (h * 0.58), w, h);
            g2.setColor(new Color(255, 255, 255, 190));
            for (int i = 0; i < 4; i++) {
                float p = (phase * 0.2f + i * 0.25f) % 1f;
                int bx = (int) (w * (0.3 + 0.13 * i) + Math.sin(phase + i) * 3);
                int by = (int) (h - 10 - (h * 0.42) * p);
                int br = 5 + (i % 2) * 3;
                g2.fillOval(bx, by, br, br);
            }
            g2.setClip(old);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(neckX - 7, 6, neckX + neckW + 7, 6);
            g2.drawLine(neckX, 6, neckX, h / 3);
            g2.drawLine(neckX + neckW, 6, neckX + neckW, h / 3);
            g2.drawPolygon(body);
            g2.dispose();
        }
    }

    /** Floating element symbols (lots of H!). They dodge the mouse and pop when clicked. */
    static class FloatingSymbols {
        static final String[] POOL = {"H", "H", "H", "H", "O", "O", "C", "N", "He", "Na", "Cl", "Fe", "Ca", "K", "S", "Mg"};
        final int n;
        final float[] x, y, sp, ph, r, pop;
        final String[] sym;
        final Color[] col;
        final Random rnd = new Random();
        float mx = -1000, my = -1000;
        String popText = null;
        float popX, popY, popAge = 1f;

        FloatingSymbols(int n) {
            this.n = n;
            x = new float[n]; y = new float[n]; sp = new float[n]; ph = new float[n]; r = new float[n]; pop = new float[n];
            sym = new String[n];
            col = new Color[n];
            for (int i = 0; i < n; i++) respawn(i, true);
        }

        void respawn(int i, boolean anywhere) {
            x[i] = rnd.nextFloat();
            y[i] = anywhere ? rnd.nextFloat() : 1.1f;
            sym[i] = POOL[rnd.nextInt(POOL.length)];
            r[i] = sym[i].equals("H") ? 27 : 18 + rnd.nextFloat() * 10;
            sp[i] = 0.0005f + rnd.nextFloat() * 0.0016f;
            ph[i] = rnd.nextFloat() * 6.28f;
            col[i] = RAINBOW[rnd.nextInt(RAINBOW.length)];
            pop[i] = -1f;
        }

        void update(int w, int h) {
            if (w <= 0 || h <= 0) return;
            for (int i = 0; i < n; i++) {
                if (pop[i] >= 0) {
                    pop[i] += 0.07f;
                    if (pop[i] > 1.2f) respawn(i, false);
                    continue;
                }
                ph[i] += 0.03f;
                y[i] -= sp[i];
                x[i] += (float) Math.sin(ph[i]) * 0.0006f;
                float dx = x[i] * w - mx, dy = y[i] * h - my;
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                if (d < 110 && d > 0.1f) {
                    float push = (110 - d) / 110f * 5f;
                    x[i] += dx / d * push / w;
                    y[i] += dy / d * push / h;
                }
                if (y[i] < -0.12f) respawn(i, false);
                if (x[i] < -0.05f) x[i] = 1.05f;
                if (x[i] > 1.05f) x[i] = -0.05f;
            }
            if (popAge < 1f) popAge += 0.025f;
        }

        boolean click(int px, int py, int w, int h) {
            for (int i = 0; i < n; i++) {
                if (pop[i] >= 0) continue;
                float dx = x[i] * w - px, dy = y[i] * h - py;
                if (dx * dx + dy * dy <= r[i] * r[i]) {
                    pop[i] = 0f;
                    popText = sym[i] + " \u2014 " + nameOf(sym[i]);
                    popX = x[i] * w;
                    popY = y[i] * h;
                    popAge = 0f;
                    return true;
                }
            }
            return false;
        }

        void paint(Graphics2D g2, int w, int h, boolean onDark) {
            for (int i = 0; i < n; i++) {
                float cx = x[i] * w, cy = y[i] * h;
                Color base = onDark ? Color.WHITE : col[i];
                if (pop[i] >= 0) {
                    float p = pop[i];
                    int rr = (int) (r[i] * (1 + p * 1.6));
                    int a = (int) (Math.max(0f, 1f - p / 1.2f) * 200);
                    g2.setStroke(new BasicStroke(3f));
                    g2.setColor(alpha(base, a));
                    g2.drawOval((int) cx - rr, (int) cy - rr, rr * 2, rr * 2);
                    for (int k = 0; k < 8; k++) {
                        double ang = k * Math.PI / 4;
                        int sx = (int) (cx + Math.cos(ang) * rr * 1.15), sy = (int) (cy + Math.sin(ang) * rr * 1.15);
                        g2.fillOval(sx - 3, sy - 3, 6, 6);
                    }
                    continue;
                }
                int d = (int) (r[i] * 2);
                g2.setColor(alpha(base, onDark ? 55 : 38));
                g2.fillOval((int) (cx - r[i]), (int) (cy - r[i]), d, d);
                g2.setStroke(new BasicStroke(1.5f));
                g2.setColor(alpha(base, onDark ? 120 : 80));
                g2.drawOval((int) (cx - r[i]), (int) (cy - r[i]), d, d);
                g2.setFont(new Font("SansSerif", Font.BOLD, (int) (r[i] * 0.95)));
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(alpha(base, onDark ? 210 : 130));
                g2.drawString(sym[i], cx - fm.stringWidth(sym[i]) / 2f, cy + fm.getAscent() / 2f - 2);
            }
            if (popText != null && popAge < 1f) {
                g2.setFont(new Font("SansSerif", Font.BOLD, 22));
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(alpha(onDark ? Color.WHITE : INK, (int) (255 * (1f - popAge))));
                g2.drawString(popText, popX - fm.stringWidth(popText) / 2f, popY - 24 - popAge * 50);
            }
        }
    }

    /** One box of the periodic table. */
    static class ElementCell extends JComponent {
        final int z;
        boolean hidden, revealed, hover, selected;
        Runnable onClick;

        ElementCell(int z) {
            this.z = z;
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                @Override public void mouseClicked(MouseEvent e) { if (onClick != null) onClick.run(); }
            });
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            int w = getWidth(), h = getHeight();
            Color base = CAT_COLORS[catOf(z)];
            g2.setColor(hover ? mix(base, Color.WHITE, 0.45f) : base);
            g2.fillRoundRect(0, 0, w - 1, h - 1, 10, 10);
            if (selected) {
                g2.setColor(INK);
                g2.setStroke(new BasicStroke(2.4f));
                g2.drawRoundRect(1, 1, w - 3, h - 3, 10, 10);
            } else if (hover) {
                g2.setColor(mix(base, INK, 0.4f));
                g2.setStroke(new BasicStroke(1.4f));
                g2.drawRoundRect(0, 0, w - 2, h - 2, 10, 10);
            }
            g2.setColor(INK);
            g2.setFont(new Font("SansSerif", Font.PLAIN, Math.max(7, Math.min(10, h / 4))));
            g2.drawString(String.valueOf(z), 4, Math.max(9, h / 4 + 1));
            String s = (!hidden || revealed) ? SYM[z - 1] : "?";
            g2.setFont(new Font("SansSerif", Font.BOLD, Math.max(10, Math.min(18, h / 2))));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(s, (w - fm.stringWidth(s)) / 2, h / 2 + fm.getAscent() / 2 + h / 10);
            g2.dispose();
        }
    }

    /** Big colorful home card that lifts when hovered. */
    static class FunCard extends JComponent {
        final String icon, title, desc;
        final Color c1, c2;
        float hover = 0, target = 0;
        Timer anim;

        FunCard(String icon, String title, String desc, Color c1, Color c2, Runnable onClick) {
            this.icon = icon;
            this.title = title;
            this.desc = desc;
            this.c1 = c1;
            this.c2 = c2;
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            anim = new Timer(15, e -> {
                hover += (target - hover) * 0.25f;
                if (Math.abs(target - hover) < 0.02f) { hover = target; ((Timer) e.getSource()).stop(); }
                repaint();
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { target = 1f; anim.start(); }
                @Override public void mouseExited(MouseEvent e) { target = 0f; anim.start(); }
                @Override public void mouseClicked(MouseEvent e) { onClick.run(); }
            });
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            int w = getWidth(), h = getHeight();
            int lift = (int) (6 * hover);
            int y0 = 8 - lift, ch = h - 14;
            g2.setColor(new Color(60, 30, 120, 26));
            g2.fillRoundRect(4, y0 + 6, w - 8, ch, 30, 30);
            g2.setPaint(new GradientPaint(0, y0, mix(c1, Color.WHITE, 0.12f * hover), w, y0 + ch, mix(c2, Color.WHITE, 0.12f * hover)));
            g2.fillRoundRect(0, y0, w, ch, 30, 30);
            g2.setColor(new Color(255, 255, 255, 40));
            g2.fillOval(w - 90, y0 - 30, 130, 130);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.PLAIN, 36));
            g2.drawString(icon, 22, y0 + 52);
            g2.setFont(new Font("SansSerif", Font.BOLD, 21));
            g2.drawString(title, 22, y0 + 86);
            g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
            g2.setColor(new Color(255, 255, 255, 230));
            g2.drawString(desc, 22, y0 + 110);
            g2.setFont(new Font("SansSerif", Font.BOLD, 24));
            g2.setColor(Color.WHITE);
            g2.drawString("\u279C", w - 48 + (int) (8 * hover), y0 + ch - 18);
            g2.dispose();
        }
    }

    /** Page container that fades each new page in. */
    static class FadePanel extends JPanel {
        float overlay = 0f;
        Timer timer;

        final FloatingSymbols fs = new FloatingSymbols(10);

        FadePanel(LayoutManager lm) {
            super(lm);
            setBackground(BG);
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    if (fs.click(e.getX(), e.getY(), getWidth(), getHeight())) repaint();
                }
                @Override public void mouseExited(MouseEvent e) { fs.mx = -1000; fs.my = -1000; }
            });
            addMouseMotionListener(new MouseMotionAdapter() {
                @Override public void mouseMoved(MouseEvent e) { fs.mx = e.getX(); fs.my = e.getY(); }
            });
            new Timer(40, e -> {
                if (isShowing()) {
                    fs.update(getWidth(), getHeight());
                    repaint();
                }
            }).start();
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            fs.paint(g2, getWidth(), getHeight(), false);
            g2.dispose();
        }

        void fade() {
            overlay = 1f;
            if (timer != null) timer.stop();
            timer = new Timer(16, e -> {
                overlay -= 0.1f;
                if (overlay <= 0f) { overlay = 0f; timer.stop(); }
                repaint();
            });
            timer.start();
        }

        @Override public void paint(Graphics g) {
            super.paint(g);
            if (overlay > 0f) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setComposite(AlphaComposite.SrcOver.derive(Math.min(1f, overlay)));
                g2.setColor(BG);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        }
    }

    /** Confetti drawn on the glass pane (mouse clicks pass straight through). */
    static class ConfettiLayer extends JComponent {
        final List<float[]> ps = new ArrayList<>();
        final Random rnd = new Random();
        final Timer timer;

        ConfettiLayer() {
            setOpaque(false);
            timer = new Timer(16, e -> tick());
        }

        @Override public boolean contains(int x, int y) { return false; }

        void burst() {
            int w = Math.max(getWidth(), 700), h = Math.max(getHeight(), 500);
            for (int i = 0; i < 150; i++) {
                double ang = Math.PI * (1.15 + rnd.nextDouble() * 0.7);
                float sp = 7 + rnd.nextFloat() * 11;
                ps.add(new float[]{
                    w / 2f + (rnd.nextFloat() - 0.5f) * 240, h * 0.38f,
                    (float) Math.cos(ang) * sp, (float) Math.sin(ang) * sp,
                    rnd.nextFloat() * 6.28f, (rnd.nextFloat() - 0.5f) * 0.4f,
                    6 + rnd.nextFloat() * 8, rnd.nextInt(RAINBOW.length)});
            }
            setVisible(true);
            timer.start();
        }

        void tick() {
            int h = getHeight();
            Iterator<float[]> it = ps.iterator();
            while (it.hasNext()) {
                float[] p = it.next();
                p[3] += 0.34f;
                p[2] *= 0.992f;
                p[0] += p[2];
                p[1] += p[3];
                p[4] += p[5];
                if (p[1] > h + 30) it.remove();
            }
            if (ps.isEmpty()) {
                timer.stop();
                setVisible(false);
            }
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            for (float[] p : ps) {
                Graphics2D gg = (Graphics2D) g2.create();
                gg.translate(p[0], p[1]);
                gg.rotate(p[4]);
                gg.setColor(RAINBOW[(int) p[7]]);
                gg.fillRect((int) (-p[6] / 2), (int) (-p[6] / 4), (int) p[6], (int) (p[6] / 2));
                gg.dispose();
            }
            g2.dispose();
        }
    }

    /** Animated progress ring. */
    static class Ring extends JComponent {
        int pct = 0;
        float shown = 0;
        final Timer timer;

        Ring() {
            timer = new Timer(16, e -> {
                float diff = pct - shown;
                if (Math.abs(diff) < 1f) {
                    shown = pct;
                    ((Timer) e.getSource()).stop();
                } else {
                    shown += Math.signum(diff) * Math.max(1f, Math.abs(diff) * 0.08f);
                }
                repaint();
            });
        }

        void setTarget(int p) {
            pct = p;
            if (!timer.isRunning()) timer.start();
        }

        void restart() {
            shown = 0;
            if (!timer.isRunning()) timer.start();
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            int size = Math.min(getWidth(), getHeight()) - 28;
            int x = (getWidth() - size) / 2, y = (getHeight() - size) / 2;
            g2.setStroke(new BasicStroke(16f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(SOFT);
            g2.drawOval(x, y, size, size);
            g2.setPaint(new GradientPaint(x, y, PURPLE, x + size, y + size, PINK));
            g2.drawArc(x, y, size, size, 90, -(int) (360 * shown / 100.0));
            g2.setColor(INK);
            g2.setFont(new Font("SansSerif", Font.BOLD, 32));
            String s = (int) shown + "%";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(s, getWidth() / 2 - fm.stringWidth(s) / 2, getHeight() / 2 + fm.getAscent() / 2 - 4);
            g2.dispose();
        }
    }

    /** Rounded animated bar. */
    static class Bar extends JComponent {
        final int value;
        float shown = 0;
        final Color c1, c2;

        Bar(int value, Color c1, Color c2) {
            this.value = value;
            this.c1 = c1;
            this.c2 = c2;
            setPreferredSize(new Dimension(100, 12));
            if (value > 0) {
                new Timer(16, e -> {
                    shown += Math.max(1f, (value - shown) * 0.12f);
                    if (shown >= value) { shown = value; ((Timer) e.getSource()).stop(); }
                    repaint();
                }).start();
            }
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            int w = getWidth(), h = getHeight();
            g2.setColor(SOFT);
            g2.fillRoundRect(0, 0, w, h, h, h);
            int fw = (int) (w * shown / 100f);
            if (fw > 0) {
                g2.setPaint(new GradientPaint(0, 0, c1, w, 0, c2));
                g2.fillRoundRect(0, 0, Math.max(fw, h), h, h, h);
            }
            g2.dispose();
        }
    }

    static class Avatar extends JComponent {
        String letter = "S";

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            smooth(g2);
            int d = Math.min(getWidth(), getHeight()) - 2;
            g2.setPaint(new GradientPaint(0, 0, PURPLE, d, d, PINK));
            g2.fillOval(1, 1, d, d);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, d / 2));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(letter, 1 + (d - fm.stringWidth(letter)) / 2, 1 + (d + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }

    // =====================================================================
    // Accounts + saved history (stored in ~/.gmethod)
    // =====================================================================
    static class AccountStore {
        final Path dir = Paths.get(System.getProperty("user.home"), ".gmethod");
        final Path usersFile = dir.resolve("users.properties");
        final Properties users = new Properties();

        AccountStore() {
            try {
                Files.createDirectories(dir);
                if (Files.exists(usersFile)) {
                    try (InputStream in = Files.newInputStream(usersFile)) {
                        users.load(in);
                    }
                }
            } catch (IOException e) {
                System.err.println("Could not read accounts: " + e.getMessage());
            }
        }

        static String key(String name) {
            return name.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");
        }

        boolean exists(String name) {
            return users.containsKey(key(name) + ".hash");
        }

        String register(String name, String email, String pass) {
            name = name.trim();
            if (!name.matches("[A-Za-z0-9_.-]{3,20}")) return "Username: 3-20 letters, numbers, . _ or -";
            if (!email.matches(".+@.+\\..+")) return "Please enter a valid email.";
            if (pass.length() < 4) return "Password must be at least 4 characters.";
            if (exists(name)) return "That username is taken. Try another!";
            String k = key(name), salt = newSalt();
            users.setProperty(k + ".name", name);
            users.setProperty(k + ".email", email);
            users.setProperty(k + ".salt", salt);
            users.setProperty(k + ".hash", hash(salt, pass));
            save();
            return null;
        }

        String login(String name, String pass) {
            if (name.trim().isEmpty() || pass.isEmpty()) return "Please enter your username and password.";
            if (!exists(name)) return "No account with that username. Tap Sign Up to create one!";
            String k = key(name);
            if (!hash(users.getProperty(k + ".salt"), pass).equals(users.getProperty(k + ".hash"))) return "Wrong password. Try again.";
            return null;
        }

        String displayName(String name) { return users.getProperty(key(name) + ".name", name); }
        String email(String name) { return users.getProperty(key(name) + ".email", ""); }

        void updateProfile(String name, String display, String email) {
            String k = key(name);
            users.setProperty(k + ".name", display);
            users.setProperty(k + ".email", email);
            save();
        }

        void setPassword(String name, String pass) {
            String k = key(name), salt = newSalt();
            users.setProperty(k + ".salt", salt);
            users.setProperty(k + ".hash", hash(salt, pass));
            save();
        }

        Path musicDir() { return dir.resolve("music"); }

        File musicFile(String name) {
            String p = users.getProperty(key(name) + ".music", "");
            if (p.isEmpty()) return null;
            File f = new File(p);
            return f.exists() ? f : null;
        }

        void setMusic(String name, String path) {
            users.setProperty(key(name) + ".music", path);
            save();
        }

        /** Copies the chosen song into the app's own folder so it still works if the original moves. */
        File importMusic(String name, File src) throws IOException {
            Files.createDirectories(musicDir());
            String safe = src.getName().replaceAll("[^A-Za-z0-9._-]", "_");
            Path dest = musicDir().resolve(key(name) + "_" + safe);
            Files.copy(src.toPath(), dest, StandardCopyOption.REPLACE_EXISTING);
            return dest.toFile();
        }

        int best(String name, int mode) {
            try {
                return Integer.parseInt(users.getProperty(key(name) + ".best" + mode, "0"));
            } catch (NumberFormatException e) {
                return 0;
            }
        }

        void setBest(String name, int mode, int score) {
            users.setProperty(key(name) + ".best" + mode, String.valueOf(score));
            save();
        }

        synchronized void save() {
            try (OutputStream out = Files.newOutputStream(usersFile)) {
                users.store(out, "G-Method accounts");
            } catch (IOException e) {
                System.err.println("Could not save accounts: " + e.getMessage());
            }
        }

        Path histFile(String name) { return dir.resolve("history_" + key(name) + ".tsv"); }

        List<String[]> loadHistory(String name) {
            List<String[]> out = new ArrayList<>();
            Path f = histFile(name);
            if (Files.exists(f)) {
                try {
                    for (String line : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                        String[] p = line.split("\t");
                        if (p.length == 3) out.add(p);
                    }
                } catch (IOException e) {
                    System.err.println("Could not read history: " + e.getMessage());
                }
            }
            return out;
        }

        void saveHistory(String name, List<String[]> h) {
            List<String> lines = new ArrayList<>();
            for (String[] r : h) lines.add(String.join("\t", r));
            try {
                Files.write(histFile(name), lines, StandardCharsets.UTF_8);
            } catch (IOException e) {
                System.err.println("Could not save history: " + e.getMessage());
            }
        }

        static String newSalt() {
            byte[] b = new byte[16];
            new SecureRandom().nextBytes(b);
            return Base64.getEncoder().encodeToString(b);
        }

        static String hash(String salt, String pass) {
            try {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                md.update(Base64.getDecoder().decode(salt));
                return Base64.getEncoder().encodeToString(md.digest(pass.getBytes(StandardCharsets.UTF_8)));
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    // =====================================================================
    // Relaxing music, generated live (soft pads + gentle plucks + echo)
    // =====================================================================
    /** Short synthesized sound effects for right and wrong answers. */
    static class Sfx {
        static volatile boolean enabled = true;

        static void correct() { tones(new double[]{523.25, 659.25, 783.99, 1046.50}, 0.10, true); }

        static void wrong() { tones(new double[]{329.63, 233.08}, 0.24, false); }

        private static void tones(double[] freqs, double noteLen, boolean bright) {
            if (!enabled) return;
            Thread t = new Thread(() -> {
                try {
                    final float sr = 44100f;
                    int per = (int) (sr * noteLen);
                    byte[] data = new byte[per * freqs.length * 2];
                    int pos = 0;
                    for (double f : freqs) {
                        double phase = 0;
                        for (int i = 0; i < per; i++) {
                            double tt = i / (double) sr;
                            double fr = bright ? f : f * (1.0 - 0.12 * tt / noteLen);
                            phase += 2 * Math.PI * fr / sr;
                            double env = Math.min(1.0, i / (sr * 0.006)) * Math.exp(-tt * (bright ? 5.5 : 3.2));
                            double s = bright
                                ? Math.sin(phase) + 0.35 * Math.sin(2 * phase)
                                : Math.sin(phase) + 0.5 * Math.sin(3 * phase) + 0.25 * Math.sin(5 * phase);
                            short v = (short) (s * env * 0.28 * 32767);
                            data[pos++] = (byte) (v & 0xFF);
                            data[pos++] = (byte) ((v >> 8) & 0xFF);
                        }
                    }
                    AudioFormat fmt = new AudioFormat(sr, 16, 1, true, false);
                    Clip clip = AudioSystem.getClip();
                    clip.open(fmt, data, 0, data.length);
                    clip.addLineListener(ev -> {
                        if (ev.getType() == LineEvent.Type.STOP) clip.close();
                    });
                    clip.start();
                } catch (Exception ignored) { }
            }, "g-method-sfx");
            t.setDaemon(true);
            t.start();
        }
    }

    static class AmbientMusic {
        static final float SR = 44100f;
        volatile File customFile = null;   // when set, this file is played (looped) instead of the built-in music
        private volatile boolean running = false;
        private volatile float volume = 0.4f;
        private volatile int gen = 0;

        boolean isRunning() { return running; }

        void setVolume(float v) { volume = Math.max(0f, Math.min(1f, v)); }

        /** The 16-bit PCM format Java will play a file in (throws if Java can't read the file). */
        static AudioFormat pcmFormatFor(File f) throws Exception {
            try (AudioInputStream in = AudioSystem.getAudioInputStream(f)) {
                AudioFormat b = in.getFormat();
                float sr = b.getSampleRate() > 0 ? b.getSampleRate() : 44100f;
                int ch = Math.min(2, Math.max(1, b.getChannels()));
                return new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, sr, 16, ch, ch * 2, sr, false);
            }
        }

        synchronized void start() throws Exception {
            if (running) return;
            final File cf = customFile;
            final AudioFormat fmt;
            final SourceDataLine ln;
            if (cf != null) {
                fmt = pcmFormatFor(cf);
                ln = AudioSystem.getSourceDataLine(fmt);
                ln.open(fmt, 32768);
            } else {
                fmt = new AudioFormat(SR, 16, 1, true, false);
                ln = AudioSystem.getSourceDataLine(fmt);
                ln.open(fmt, 16384);
            }
            ln.start();
            final int my = ++gen;
            running = true;
            Thread t = new Thread(() -> {
                if (cf != null) renderFile(ln, my, cf, fmt);
                else render(ln, my);
            }, "g-method-music");
            t.setDaemon(true);
            t.start();
        }

        /** Plays the player's own file over and over, using the volume slider. */
        private void renderFile(SourceDataLine ln, int my, File f, AudioFormat target) {
            byte[] buf = new byte[8192];
            int frame = Math.max(2, target.getFrameSize());
            try {
                while (running && gen == my) {
                    long total = 0;
                    try (AudioInputStream raw = AudioSystem.getAudioInputStream(f);
                         AudioInputStream pcm = AudioSystem.getAudioInputStream(target, raw)) {
                        int n;
                        while (running && gen == my && (n = pcm.read(buf, 0, buf.length)) > 0) {
                            n -= n % frame;
                            float gain = Math.min(2f, volume * 2f);
                            for (int i = 0; i + 1 < n; i += 2) {
                                int s = (short) ((buf[i] & 0xFF) | (buf[i + 1] << 8));
                                s = Math.round(s * gain);
                                if (s > 32767) s = 32767;
                                if (s < -32768) s = -32768;
                                buf[i] = (byte) (s & 0xFF);
                                buf[i + 1] = (byte) ((s >> 8) & 0xFF);
                            }
                            if (n > 0) ln.write(buf, 0, n);
                            total += n;
                        }
                    }
                    if (total == 0) break;   // empty file, don't spin
                }
            } catch (Exception ex) {
                System.err.println("Music error: " + ex.getMessage());
            } finally {
                ln.stop();
                ln.close();
            }
        }

        synchronized void stop() { running = false; }

        private static double pad(double[] notes, double t) {
            double sum = 0;
            for (double f : notes) {
                sum += Math.sin(2 * Math.PI * f * t) * 0.5
                     + Math.sin(2 * Math.PI * f * 1.004 * t) * 0.3
                     + Math.sin(2 * Math.PI * f * 2 * t) * 0.12;
            }
            return sum / notes.length * 0.9;
        }

        private void render(SourceDataLine ln, int my) {
            final double[][] chords = {
                {220.00, 261.63, 329.63, 392.00},   // Am7
                {174.61, 220.00, 261.63, 329.63},   // Fmaj7
                {130.81, 196.00, 261.63, 329.63},   // Cmaj7
                {196.00, 246.94, 293.66, 392.00}    // G
            };
            final double[] pent = {440.00, 523.25, 587.33, 659.25, 783.99, 880.00};
            final double chordLen = 8.0, fade = 3.0;
            final int frames = 2048;
            byte[] buf = new byte[frames * 2];
            float[] delay = new float[(int) (SR * 0.37)];
            int di = 0;
            double[] pf = new double[8], ps = new double[8];
            int pc = 0;
            double nextPluck = 0.5;
            Random rnd = new Random();
            long s = 0;
            try {
                while (running && gen == my) {
                    for (int i = 0; i < frames; i++, s++) {
                        double t = s / (double) SR;
                        int k = (int) (t / chordLen);
                        double lt = t - k * chordLen;
                        double x = Math.min(1.0, lt / fade);
                        double v = pad(chords[k % 4], t) * Math.sin(x * Math.PI / 2);
                        if (k > 0 && lt < fade) v += pad(chords[(k - 1) % 4], t) * Math.cos(lt / fade * Math.PI / 2);

                        if (t >= nextPluck) {
                            int slot = pc++ % 8;
                            pf[slot] = pent[rnd.nextInt(pent.length)];
                            ps[slot] = t;
                            nextPluck = t + 0.7 + rnd.nextDouble() * 1.1;
                        }
                        for (int j = 0; j < 8; j++) {
                            if (pf[j] <= 0) continue;
                            double age = t - ps[j];
                            if (age > 4.5) { pf[j] = 0; continue; }
                            double env = (1 - Math.exp(-age * 70)) * Math.exp(-1.6 * age);
                            v += 0.22 * env * (Math.sin(2 * Math.PI * pf[j] * age) + 0.3 * Math.sin(4 * Math.PI * pf[j] * age));
                        }

                        double echo = delay[di];
                        delay[di] = (float) (v + echo * 0.42);
                        di = (di + 1) % delay.length;
                        double out = (v + echo * 0.55) * 0.32 * volume;
                        out = Math.max(-1.0, Math.min(1.0, out));
                        short sample = (short) (out * 32767);
                        buf[2 * i] = (byte) (sample & 0xFF);
                        buf[2 * i + 1] = (byte) ((sample >> 8) & 0xFF);
                    }
                    ln.write(buf, 0, buf.length);
                }
            } finally {
                ln.stop();
                ln.close();
            }
        }
    }

    // =====================================================================
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) { }
        SwingUtilities.invokeLater(() -> new GMethodApp().setVisible(true));
    }
}
