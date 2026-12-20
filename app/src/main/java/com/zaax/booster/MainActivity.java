
package com.zaax.booster;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ActivityManager;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Process;
import android.os.StatFs;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.FileReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {

    private final int BG = Color.rgb(2, 8, 13);
    private final int PANEL = Color.rgb(5, 19, 25);
    private final int PANEL2 = Color.rgb(8, 29, 36);
    private final int NEON = Color.rgb(0, 224, 247);
    private final int WHITE = Color.rgb(235, 248, 250);
    private final int MUTED = Color.rgb(145, 174, 184);
    private final int GREEN = Color.rgb(0, 230, 170);

    private static final int PAGE_PROFILE = 0;
    private static final int PAGE_LOBI = 1;
    private static final int PAGE_LAB = 2;

    private static final String PREFS = "zaax_game_library";
    private static final String KEY_GAMES = "saved_games";

    private final Handler handler = new Handler();

    private FrameLayout pageContainer;
    private TextView profileTab, lobbyTab, labTab;

    private TextView cpuValue, cpuDetail;
    private TextView ramValue, ramDetail;
    private TextView storageValue, storageDetail;
    private TextView networkValue, networkStatus;

    private LinearLayout gameListContainer;
    private EditText searchInput;
    private ProgressBar ramBar, storageBar;

    private int currentPage = PAGE_LOBI;

    // Menyimpan game yang menunggu izin overlay.
    private int pendingGamePosition = -1;

    private final ArrayList<String> gamePackages = new ArrayList<>();
    private final ArrayList<String> gameNames = new ArrayList<>();

    private final String[] featureNames = {
            "BOOST GAME", "ANTI LAG",
            "BOOST PING", "GAMING MONITOR",
            "FAST TOUCH", "REFRESH RATE",
            "DEVICE INFO", "CPU INFO",
            "RESOLUTION", "STORAGE INFO"
    };

    private final String[] featureIcons = {
            "⚡", "◈", "⌁", "▣", "✦",
            "◉", "▤", "⌘", "▧", "▥"
    };

    private static class AppEntry {
        String name;
        String packageName;

        AppEntry(String name, String packageName) {
            this.name = name;
            this.packageName = packageName;
        }
    }

    private final Runnable updateTask = new Runnable() {
        @Override
        public void run() {
            if (isFinishing() || isDestroyed()) return;
            updateDashboard();
            handler.postDelayed(this, 2000);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        if (Build.VERSION.SDK_INT >= 28) {
            getWindow().setNavigationBarDividerColor(PANEL);
        }

        loadGameLibrary();
        discoverInstalledGames();
        buildMainLayout();
        showPage(PAGE_LOBI);
    }

    // MAIN LAYOUT

    private void buildMainLayout() {
        LinearLayout main = new LinearLayout(this);
        main.setOrientation(LinearLayout.VERTICAL);
        main.setBackgroundColor(BG);

        pageContainer = new FrameLayout(this);
        pageContainer.setBackgroundColor(BG);

        main.addView(pageContainer,
                new LinearLayout.LayoutParams(-1, 0, 1));

        buildBottomNavigation(main);
        setContentView(main);
    }

    // NAVIGATION

    private void buildBottomNavigation(LinearLayout parent) {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(dp(8), dp(7), dp(8), dp(7));
        nav.setBackground(outline(PANEL, 30, NEON));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, dp(76));

        params.setMargins(dp(16), dp(4), dp(16), dp(9));
        parent.addView(nav, params);

        profileTab = createNavItem("♟", "PROFILE");
        lobbyTab = createNavItem("🎮", "LOBBY");
        labTab = createNavItem("♜", "LAB");

        nav.addView(profileTab, new LinearLayout.LayoutParams(0, -1, 1));
        nav.addView(lobbyTab, new LinearLayout.LayoutParams(0, -1, 1));
        nav.addView(labTab, new LinearLayout.LayoutParams(0, -1, 1));

        profileTab.setOnClickListener(v -> showPage(PAGE_PROFILE));
        lobbyTab.setOnClickListener(v -> showPage(PAGE_LOBI));
        labTab.setOnClickListener(v -> showPage(PAGE_LAB));
    }

    private TextView createNavItem(String icon, String label) {
        TextView item = new TextView(this);
        item.setText(icon + "\n" + label);
        item.setTextSize(11);
        item.setGravity(Gravity.CENTER);
        item.setLineSpacing(dp(2), 1f);
        item.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        item.setPadding(dp(5), dp(5), dp(5), dp(5));
        return item;
    }

    private void updateNavigationStyle() {
        if (profileTab == null) return;

        styleNavItem(profileTab, currentPage == PAGE_PROFILE);
        styleNavItem(lobbyTab, currentPage == PAGE_LOBI);
        styleNavItem(labTab, currentPage == PAGE_LAB);
    }

    private void styleNavItem(TextView item, boolean selected) {
        item.animate().cancel();
        item.setTextColor(selected ? BG : MUTED);
        item.setBackground(selected
                ? round(NEON, 30)
                : transparentRound(30));

        item.animate()
                .scaleX(selected ? 1f : 0.94f)
                .scaleY(selected ? 1f : 0.94f)
                .setDuration(180)
                .start();
    }

    // PAGE CONTROL

    private void showPage(int page) {
        currentPage = page;
        pageContainer.removeAllViews();

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(20), dp(18), dp(26));

        scroll.addView(root);

        if (page == PAGE_PROFILE) {
            buildProfilePage(root);
        } else if (page == PAGE_LOBI) {
            buildLobbyPage(root);
        } else {
            buildLabPage(root);
        }

        pageContainer.addView(scroll,
                new FrameLayout.LayoutParams(-1, -1));

        updateNavigationStyle();
        updateDashboard();
    }

    // LOBBY HEADER

    private void buildLobbyHeader(LinearLayout root) {
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);

        TextView logo = text("ZAAX", 39, NEON, true);
        logo.setLetterSpacing(0.16f);
        brand.addView(logo);

        TextView lobby = text("G A M E   L O B B Y",
                12, WHITE, true);
        lobby.setLetterSpacing(0.10f);
        brand.addView(lobby);

        brand.addView(text(
                "Your games. Your space. Powered by ZAAX",
                10, MUTED, false));

        header.addView(brand,
                new LinearLayout.LayoutParams(0, -2, 1));

        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setGravity(Gravity.CENTER);

        TextView version = text("ZAAX v2.0", 10, WHITE, true);
        version.setGravity(Gravity.CENTER);
        version.setPadding(dp(10), dp(7), dp(10), dp(3));
        version.setBackground(outline(PANEL2, 18, NEON));
        right.addView(version);

        TextView status = text("● SYSTEM READY", 8, GREEN, true);
        status.setGravity(Gravity.CENTER);
        right.addView(status);

        header.addView(right);
        root.addView(header);
    }

    // GAME LOBBY

    private void buildLobbyPage(LinearLayout root) {
        root.setPadding(dp(16), dp(17), dp(16), dp(24));

        buildLobbyHeader(root);
        addSpace(root, 19);

        LinearLayout hero = new LinearLayout(this);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.setPadding(dp(13), dp(15), dp(13), dp(15));
        hero.setBackground(outlineGradient(PANEL2, 25, NEON));

        LinearLayout logoBox = new LinearLayout(this);
        logoBox.setGravity(Gravity.CENTER);
        logoBox.setBackground(outline(BG, 100, NEON));

        TextView zx = text("ZX", 37, WHITE, true);
        zx.setGravity(Gravity.CENTER);
        zx.setLetterSpacing(-0.05f);
        logoBox.addView(zx);

        LinearLayout.LayoutParams logoParams =
                new LinearLayout.LayoutParams(dp(105), dp(105));

        logoParams.setMargins(0, 0, dp(13), 0);
        hero.addView(logoBox, logoParams);

        View divider = new View(this);
        divider.setBackgroundColor(NEON);

        LinearLayout.LayoutParams dividerParams =
                new LinearLayout.LayoutParams(dp(2), dp(105));

        dividerParams.setMargins(0, 0, dp(14), 0);
        hero.addView(divider, dividerParams);

        LinearLayout heroText = new LinearLayout(this);
        heroText.setOrientation(LinearLayout.VERTICAL);

        heroText.addView(text("ZAAX GAMING CENTER",
                11, NEON, true));
        addSpace(heroText, 8);

        heroText.addView(text("GAME CORNER",
                24, WHITE, true));
        addSpace(heroText, 7);

        heroText.addView(text(
                "Manage your installed games\nin one place.",
                11, MUTED, false));
        addSpace(heroText, 12);

        heroText.addView(text("●  GAME LIBRARY READY",
                10, NEON, true));

        hero.addView(heroText,
                new LinearLayout.LayoutParams(0, -2, 1));

        root.addView(hero);
        addSpace(root, 23);

        LinearLayout libraryHeader = new LinearLayout(this);
        libraryHeader.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout heading = new LinearLayout(this);
        heading.setOrientation(LinearLayout.VERTICAL);

        heading.addView(text("🎮  GAME LIBRARY",
                19, WHITE, true));
        heading.addView(text("Your installed game collection",
                10, MUTED, false));

        libraryHeader.addView(heading,
                new LinearLayout.LayoutParams(0, -2, 1));

        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setTextSize(11);
        search.setHint("⌕  Cari game...");
        search.setHintTextColor(MUTED);
        search.setTextColor(WHITE);
        search.setPadding(dp(12), 0, dp(12), 0);
        search.setBackground(outline(PANEL, 30, NEON));

        LinearLayout.LayoutParams searchParams =
                new LinearLayout.LayoutParams(dp(145), dp(48));

        libraryHeader.addView(search, searchParams);
        searchInput = search;

        root.addView(libraryHeader);
        addSpace(root, 13);

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
                renderGameLibrary(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        gameListContainer = new LinearLayout(this);
        gameListContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(gameListContainer);

        addSpace(root, 14);

        Button addGame = new Button(this);
        addGame.setText("＋  ADD GAME");
        addGame.setTextColor(NEON);
        addGame.setTextSize(16);
        addGame.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        addGame.setAllCaps(false);
        addGame.setBackground(outlineGradient(BG, 30, NEON));
        addGame.setOnClickListener(v -> addGameDialog());

        root.addView(addGame,
                new LinearLayout.LayoutParams(-1, dp(59)));

        addSpace(root, 10);

        LinearLayout info = new LinearLayout(this);
        info.setGravity(Gravity.CENTER_VERTICAL);
        info.setPadding(dp(11), dp(10), dp(11), dp(10));
        info.setBackground(outline(PANEL, 13,
                Color.rgb(0, 105, 125)));

        info.addView(text("ⓘ", 23, NEON, true));
        addHorizontalSpace(info, 10);

        LinearLayout infoText = new LinearLayout(this);
        infoText.setOrientation(LinearLayout.VERTICAL);

        infoText.addView(text(
                "If your game is not listed, click Add Game.",
                10, NEON, true));

        infoText.addView(text(
                "ZAAX supports most Android games.",
                9, MUTED, false));

        info.addView(infoText);
        root.addView(info);
        addSpace(root, 17);

        TextView footer = text(
                "POWERED BY ZAAX  •  ZAAX × ALBY",
                10, MUTED, true);

        footer.setGravity(Gravity.CENTER);
        footer.setLetterSpacing(0.08f);
        root.addView(footer);

        renderGameLibrary("");
    }

    // GAME CARDS

    private void renderGameLibrary(String filter) {
        if (gameListContainer == null) return;

        gameListContainer.removeAllViews();

        int shown = 0;
        String query = filter == null
                ? "" : filter.trim().toLowerCase(Locale.ROOT);

        for (int i = 0; i < gamePackages.size(); i++) {
            final int position = i;
            String name = gameNames.get(i);
            String packageName = gamePackages.get(i);

            if (!name.toLowerCase(Locale.ROOT).contains(query)
                    && !packageName.toLowerCase(Locale.ROOT).contains(query)) {
                continue;
            }

            shown++;

            LinearLayout card = new LinearLayout(this);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(10), dp(11), dp(9), dp(11));
            card.setBackground(outlineGradient(PANEL2, 22,
                    Color.rgb(0, 145, 160)));

            ImageView appIcon = new ImageView(this);
            appIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            appIcon.setBackground(round(BG, 17));

            try {
                Drawable icon = getPackageManager()
                        .getApplicationIcon(packageName);
                appIcon.setImageDrawable(icon);
            } catch (Exception e) {
                appIcon.setImageDrawable(null);
                appIcon.setBackground(outline(BG, 17, NEON));
                appIcon.setContentDescription("ZAAX GAME");
            }

            LinearLayout.LayoutParams iconParams =
                    new LinearLayout.LayoutParams(dp(78), dp(78));

            iconParams.setMargins(0, 0, dp(12), 0);
            card.addView(appIcon, iconParams);

            LinearLayout details = new LinearLayout(this);
            details.setOrientation(LinearLayout.VERTICAL);

            TextView gameName = text(name, 13, WHITE, true);
            gameName.setMaxLines(1);
            gameName.setEllipsize(
                    android.text.TextUtils.TruncateAt.END);
            details.addView(gameName);

            addSpace(details, 4);

            TextView packageText = text(
                    packageName, 8, MUTED, false);

            packageText.setMaxLines(1);
            packageText.setEllipsize(
                    android.text.TextUtils.TruncateAt.END);

            details.addView(packageText);
            addSpace(details, 7);

            details.addView(text("🎮 Installed", 9, NEON, true));

            card.addView(details,
                    new LinearLayout.LayoutParams(0, -2, 1));

            Button play = new Button(this);
            play.setText("▶ PLAY");
            play.setTextColor(NEON);
            play.setTextSize(12);
            play.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            play.setAllCaps(false);
            play.setPadding(dp(7), 0, dp(7), 0);
            play.setBackground(outline(BG, 17, NEON));
            play.setOnClickListener(v -> launchGame(position));

            LinearLayout.LayoutParams playParams =
                    new LinearLayout.LayoutParams(dp(94), dp(53));

            playParams.setMargins(dp(5), 0, dp(5), 0);
            card.addView(play, playParams);

            Button settings = new Button(this);
            settings.setText("⚙");
            settings.setTextColor(NEON);
            settings.setTextSize(17);
            settings.setAllCaps(false);
            settings.setPadding(0, 0, 0, 0);
            settings.setBackground(outline(BG, 15, NEON));
            settings.setOnClickListener(v -> gameSettings(position));

            card.addView(settings,
                    new LinearLayout.LayoutParams(dp(48), dp(53)));

            gameListContainer.addView(card,
                    new LinearLayout.LayoutParams(-1, -2));

            addSpace(gameListContainer, 9);
        }

        if (shown == 0) {
            LinearLayout empty = new LinearLayout(this);
            empty.setOrientation(LinearLayout.VERTICAL);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(15), dp(28), dp(15), dp(28));
            empty.setBackground(outline(PANEL, 20, NEON));

            empty.addView(text("⌕", 35, NEON, true));
            addSpace(empty, 7);

            TextView message = text(
                    query.isEmpty()
                            ? "YOUR LOBBY IS EMPTY"
                            : "NO GAME FOUND",
                    13, WHITE, true);

            message.setGravity(Gravity.CENTER);
            empty.addView(message);
            addSpace(empty, 5);

            TextView subtitle = text(
                    query.isEmpty()
                            ? "Tap ADD GAME to build your collection."
                            : "Try another game name.",
                    10, MUTED, false);

            subtitle.setGravity(Gravity.CENTER);
            empty.addView(subtitle);
            gameListContainer.addView(empty);
        }
    }

    private void gameSettings(int position) {
        if (position < 0 || position >= gameNames.size()) return;

        String name = gameNames.get(position);

        AlertDialog dialog = zaaxDialog("GAME SETTINGS")
                .setMessage(name + "\n\nChoose an action.")
                .setPositiveButton("PLAY",
                        (d, w) -> launchGame(position))
                .setNegativeButton("REMOVE",
                        (d, w) -> confirmRemove(position))
                .setNeutralButton("CLOSE", null)
                .create();

        styleDialog(dialog);
        dialog.show();
    }

    // PROFILE

    private void buildProfilePage(LinearLayout root) {
        addPageHeader(root, "USER PROFILE",
                "Your ZAAX identity and device information");

        LinearLayout profile = card(PANEL2);
        profile.setPadding(dp(20), dp(22), dp(20), dp(22));

        TextView avatar = text("ZX", 38, NEON, true);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(outline(BG, 60, NEON));

        LinearLayout.LayoutParams avatarParams =
                new LinearLayout.LayoutParams(dp(90), dp(90));

        avatarParams.gravity = Gravity.CENTER;
        profile.addView(avatar, avatarParams);

        addSpace(profile, 15);

        TextView owner = text("OWNER ALBY", 21, WHITE, true);
        owner.setGravity(Gravity.CENTER);
        profile.addView(owner);

        TextView role = text("ZAAX SYSTEM USER", 10, NEON, true);
        role.setGravity(Gravity.CENTER);
        profile.addView(role);

        addSpace(profile, 17);

        TextView status = text(
                "● ZAAX SYSTEM ACTIVE", 11, GREEN, true);

        status.setGravity(Gravity.CENTER);
        profile.addView(status);

        root.addView(profile);
        addSpace(root, 22);

        addSection(root, "DEVICE INFORMATION",
                "Current Android device details");
        addSpace(root, 12);

        LinearLayout device = card(PANEL);
        device.setPadding(dp(16), dp(16), dp(16), dp(16));

        addInfoRow(device, "MODEL", Build.MODEL);
        addInfoRow(device, "BRAND", Build.BRAND);
        addInfoRow(device, "ANDROID", Build.VERSION.RELEASE);
        addInfoRow(device, "SDK", String.valueOf(Build.VERSION.SDK_INT));
        addInfoRow(device, "PROCESS ID", String.valueOf(Process.myPid()));
        addInfoRow(device, "CPU CORES",
                String.valueOf(Runtime.getRuntime()
                        .availableProcessors()));

        root.addView(device);
        addSpace(root, 22);

        addSection(root, "ABOUT ZAAX",
                "Booster project information");
        addSpace(root, 12);

        LinearLayout about = card(PANEL);
        about.setPadding(dp(16), dp(16), dp(16), dp(16));

        about.addView(text("BOOSTER ZAAX", 17, NEON, true));
        addSpace(about, 7);

        about.addView(text(
                "ULTIMATE BOOSTER • VERSION 2.0",
                11, WHITE, true));

        addSpace(about, 10);

        about.addView(text(
                "A gaming utility dashboard for device monitoring, "
                        + "game organization, and quick access to Android settings.",
                12, MUTED, false));

        addSpace(about, 16);

        about.addView(text(
                "POWERED BY ZAAX  •  ZAAX × ALBY",
                10, NEON, true));

        root.addView(about);
        addSpace(root, 20);

        Button info = featureButton("▤", "FULL DEVICE INFO");
        info.setOnClickListener(v -> deviceInfo());
        root.addView(info);
    }

    private void addPageHeader(LinearLayout root,
                               String title, String subtitle) {
        TextView logo = text("ZAAX", 32, NEON, true);
        logo.setLetterSpacing(0.13f);
        root.addView(logo);

        root.addView(text(title, 17, WHITE, true));
        addSpace(root, 4);
        root.addView(text(subtitle, 10, MUTED, false));
        addSpace(root, 22);
    }

    private void addInfoRow(LinearLayout parent,
                            String label, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, dp(8));

        TextView left = text(label, 10, MUTED, true);
        TextView right = text(
                value == null ? "N/A" : value, 12, WHITE, true);

        right.setGravity(Gravity.RIGHT);

        row.addView(left,
                new LinearLayout.LayoutParams(0, -2, 1));

        row.addView(right);
        parent.addView(row);
    }

    // LAB

    private void buildLabPage(LinearLayout root) {
        addPageHeader(root, "ZAAX LAB",
                "Gaming tools and device performance");

        LinearLayout hero = card(PANEL2);
        hero.setPadding(dp(18), dp(18), dp(18), dp(18));

        hero.addView(text("PERFORMANCE LAB", 12, NEON, true));
        addSpace(hero, 8);

        hero.addView(text(
                "MONITOR • TEST • CONTROL", 19, WHITE, true));

        addSpace(hero, 5);

        hero.addView(text(
                "Device readings and gaming utilities.",
                11, MUTED, false));

        root.addView(hero);
        addSpace(root, 22);

        addSection(root, "LIVE MONITORING",
                "Device performance readings");
        addSpace(root, 13);

        LinearLayout cpuCard = card(PANEL);
        cpuCard.setPadding(dp(18), dp(17), dp(18), dp(17));

        cpuCard.addView(text("◉  PROCESSOR", 13, WHITE, true));
        addSpace(cpuCard, 15);

        cpuValue = text("-- GHz", 34, NEON, true);
        cpuCard.addView(cpuValue);

        cpuDetail = text(
                "Reading processor frequency...", 11, MUTED, false);

        cpuCard.addView(cpuDetail);
        addSpace(root, 12);
        root.addView(cpuCard);

        LinearLayout ramCard = card(PANEL);
        ramCard.setPadding(dp(18), dp(17), dp(18), dp(17));

        ramCard.addView(text("▣  MEMORY USAGE", 13, WHITE, true));
        addSpace(ramCard, 12);

        ramValue = text("--%", 29, NEON, true);
        ramCard.addView(ramValue);

        ramDetail = text("Reading memory...", 11, MUTED, false);
        ramCard.addView(ramDetail);

        addSpace(ramCard, 12);
        ramBar = progressBar();
        ramCard.addView(ramBar);

        addSpace(root, 12);
        root.addView(ramCard);

        LinearLayout storageCard = card(PANEL);
        storageCard.setPadding(dp(18), dp(17), dp(18), dp(17));

        storageCard.addView(text("▤  STORAGE", 13, WHITE, true));
        addSpace(storageCard, 12);

        storageValue = text("--%", 29, NEON, true);
        storageCard.addView(storageValue);

        storageDetail = text(
                "Reading storage...", 11, MUTED, false);

        storageCard.addView(storageDetail);
        addSpace(storageCard, 12);

        storageBar = progressBar();
        storageCard.addView(storageBar);

        addSpace(root, 12);
        root.addView(storageCard);

        LinearLayout networkCard = card(PANEL);
        networkCard.setPadding(dp(18), dp(17), dp(18), dp(17));

        LinearLayout networkHeader = new LinearLayout(this);
        networkHeader.setGravity(Gravity.CENTER_VERTICAL);

        networkHeader.addView(text(
                "⌁  NETWORK", 14, WHITE, true),
                new LinearLayout.LayoutParams(0, -2, 1));

        networkStatus = text("CHECKING", 10, NEON, true);
        networkHeader.addView(networkStatus);
        networkCard.addView(networkHeader);

        addSpace(networkCard, 16);

        networkValue = text("NETWORK --", 21, NEON, true);
        networkCard.addView(networkValue);

        addSpace(networkCard, 5);

        networkCard.addView(text(
                "Use BOOST PING to test internet response.",
                11, MUTED, false));

        addSpace(root, 12);
        root.addView(networkCard);

        addSpace(root, 24);

        addSection(root, "ZAAX CONTROL CENTER",
                "Gaming tools and device settings");

        addSpace(root, 13);

        for (int i = 0; i < featureNames.length; i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);

            Button first = featureButton(
                    featureIcons[i], featureNames[i]);

            row.addView(first,
                    new LinearLayout.LayoutParams(0, dp(64), 1));

            row.addView(new View(this),
                    new LinearLayout.LayoutParams(dp(10), 1));

            if (i + 1 < featureNames.length) {
                Button second = featureButton(
                        featureIcons[i + 1], featureNames[i + 1]);

                row.addView(second,
                        new LinearLayout.LayoutParams(0, dp(64), 1));
            }

            root.addView(row);
            addSpace(root, 10);
        }

        addSpace(root, 15);

        TextView footer = text(
                "POWERED BY ZAAX  •  ZAAX × ALBY",
                11, MUTED, true);

        footer.setGravity(Gravity.CENTER);
        root.addView(footer);
    }

    // GAME LIBRARY STORAGE

    private void loadGameLibrary() {
        gamePackages.clear();
        gameNames.clear();

        Set<String> saved = getSharedPreferences(
                PREFS, MODE_PRIVATE)
                .getStringSet(KEY_GAMES, new HashSet<>());

        if (saved == null) return;

        for (String packageName : new HashSet<>(saved)) {
            String name = getAppName(packageName);

            if (name != null) {
                gamePackages.add(packageName);
                gameNames.add(name);
            }
        }
    }

    private void saveGameLibrary() {
        getSharedPreferences(PREFS, MODE_PRIVATE)
                .edit()
                .putStringSet(KEY_GAMES,
                        new HashSet<>(gamePackages))
                .apply();
    }

    private String getAppName(String packageName) {
        try {
            ApplicationInfo info = getPackageManager()
                    .getApplicationInfo(packageName, 0);

            return getPackageManager()
                    .getApplicationLabel(info).toString();

        } catch (Exception e) {
            return null;
        }
    }

    private void discoverInstalledGames() {
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);

        java.util.List<ResolveInfo> apps =
                getPackageManager().queryIntentActivities(intent, 0);

        for (ResolveInfo resolve : apps) {
            if (resolve.activityInfo == null) continue;

            ApplicationInfo info =
                    resolve.activityInfo.applicationInfo;

            if (info == null) continue;

            boolean isGame = (info.flags
                    & ApplicationInfo.FLAG_IS_GAME) != 0;

            if (!isGame) continue;

            String packageName = info.packageName;

            if (!gamePackages.contains(packageName)) {
                String name = getAppName(packageName);

                if (name != null) {
                    gamePackages.add(packageName);
                    gameNames.add(name);
                }
            }
        }

        saveGameLibrary();
    }

    private void addGameDialog() {
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);

        java.util.List<ResolveInfo> apps =
                getPackageManager().queryIntentActivities(intent, 0);

        ArrayList<AppEntry> entries = new ArrayList<>();

        for (ResolveInfo resolve : apps) {
            if (resolve.activityInfo == null) continue;

            ApplicationInfo info =
                    resolve.activityInfo.applicationInfo;

            if (info == null) continue;

            if ((info.flags & ApplicationInfo.FLAG_SYSTEM) != 0) {
                continue;
            }

            String packageName = info.packageName;

            if (gamePackages.contains(packageName)) continue;

            String name = getAppName(packageName);
            if (name == null) continue;

            boolean exists = false;

            for (AppEntry entry : entries) {
                if (entry.packageName.equals(packageName)) {
                    exists = true;
                    break;
                }
            }

            if (!exists) {
                entries.add(new AppEntry(name, packageName));
            }
        }

        if (entries.isEmpty()) {
            show("ADD GAME",
                    "Tidak ada aplikasi baru yang tersedia.");
            return;
        }

        Collections.sort(entries,
                (a, b) -> a.name.compareToIgnoreCase(b.name));

        String[] choices = new String[entries.size()];

        for (int i = 0; i < entries.size(); i++) {
            choices[i] = entries.get(i).name;
        }

        ArrayAdapter<String> adapter =
                new ArrayAdapter<String>(
                        this,
                        android.R.layout.select_dialog_item,
                        choices) {

            @Override
            public View getView(int position, View convertView,
                                ViewGroup parent) {

                TextView item = (TextView) super.getView(
                        position, convertView, parent);

                item.setTextColor(WHITE);
                item.setTextSize(15);
                item.setPadding(
                        dp(20), dp(13), dp(20), dp(13));

                return item;
            }
        };

        AlertDialog dialog = zaaxDialog("SELECT APP")
                .setAdapter(adapter, (d, which) -> {
                    AppEntry entry = entries.get(which);

                    if (!gamePackages.contains(entry.packageName)) {
                        gamePackages.add(entry.packageName);
                        gameNames.add(entry.name);

                        saveGameLibrary();

                        renderGameLibrary(searchInput == null
                                ? "" : searchInput.getText().toString());

                        zaaxToast(entry.name + " ADDED");
                    }
                })
                .setNegativeButton("CLOSE", null)
                .create();

        styleDialog(dialog);
        dialog.show();
    }

    private void removeGame(int position) {
        if (position < 0 || position >= gamePackages.size()) return;

        String name = gameNames.get(position);

        gamePackages.remove(position);
        gameNames.remove(position);

        saveGameLibrary();

        renderGameLibrary(searchInput == null
                ? "" : searchInput.getText().toString());

        zaaxToast(name + " REMOVED");
    }

    // PLAY GAME + ZAAX GAMING PANEL

    private void launchGame(int position) {
        if (position < 0 || position >= gamePackages.size()) return;

        String packageName = gamePackages.get(position);
        String name = gameNames.get(position);

        Intent launch = getPackageManager()
                .getLaunchIntentForPackage(packageName);

        if (launch == null) {
            show("GAME UNAVAILABLE",
                    name + " tidak dapat dibuka.");
            return;
        }

        // Minta izin overlay sebelum membuka panel.
        if (Build.VERSION.SDK_INT >= 23
                && !Settings.canDrawOverlays(this)) {

            pendingGamePosition = position;

            AlertDialog dialog = zaaxDialog("ZAAX PANEL PERMISSION")
                    .setMessage(
                            "Izinkan BOOSTER ZAAX menampilkan Gaming Panel "
                                    + "di atas game.\n\n"
                                    + "Setelah izin diberikan, game akan "
                                    + "dibuka secara otomatis.")
                    .setPositiveButton("ALLOW", (d, w) -> {
                        try {
                            Intent permission = new Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:" + getPackageName()));

                            startActivity(permission);

                        } catch (Exception e) {
                            pendingGamePosition = -1;
                            show("PERMISSION ERROR",
                                    "Pengaturan izin overlay tidak dapat dibuka.");
                        }
                    })
                    .setNegativeButton("CANCEL", (d, w) -> {
                        pendingGamePosition = -1;
                    })
                    .create();

            styleDialog(dialog);
            dialog.show();
            return;
        }

        try {
            // Jalankan GamingPanelService.
            Intent panelService = new Intent(
                    MainActivity.this,
                    GamingPanelService.class);

            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(panelService);
            } else {
                startService(panelService);
            }

            zaaxToast("ZAAX GAMING PANEL STARTING");

            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

            // Beri waktu service membuat overlay sebelum game dibuka.
            handler.postDelayed(() -> {
                try {
                    startActivity(launch);
                } catch (Exception e) {
                    show("LAUNCH ERROR",
                            "Tidak dapat membuka " + name);
                }
            }, 600);

        } catch (Exception e) {
            show("ZAAX PANEL ERROR",
                    "Gaming Panel tidak dapat dijalankan.\n\n"
                            + "Periksa izin overlay dan service.");
        }
    }

    private void confirmRemove(int position) {
        if (position < 0 || position >= gameNames.size()) return;

        String name = gameNames.get(position);

        AlertDialog dialog = zaaxDialog("REMOVE GAME")
                .setMessage("Hapus " + name
                        + " dari ZAAX Game Library?\n"
                        + "Aplikasi tidak akan di-uninstall.")
                .setPositiveButton("REMOVE",
                        (d, w) -> removeGame(position))
                .setNegativeButton("CANCEL", null)
                .create();

        styleDialog(dialog);
        dialog.show();
    }

    // DIALOGS

    private AlertDialog.Builder zaaxDialog(String title) {
        return new AlertDialog.Builder(
                this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(title);
    }

    private void styleDialog(AlertDialog dialog) {
        dialog.setOnShowListener(d -> {
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawable(
                        round(PANEL2, 22));
            }

            int titleId = getResources().getIdentifier(
                    "alertTitle", "id", "android");

            TextView titleView = dialog.findViewById(titleId);

            TextView messageView =
                    dialog.findViewById(android.R.id.message);

            if (titleView != null) {
                titleView.setTextColor(NEON);
                titleView.setTypeface(
                        Typeface.DEFAULT, Typeface.BOLD);
            }

            if (messageView != null) {
                messageView.setTextColor(WHITE);
                messageView.setTextSize(15);
            }

            Button positive =
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE);

            Button negative =
                    dialog.getButton(AlertDialog.BUTTON_NEGATIVE);

            Button neutral =
                    dialog.getButton(AlertDialog.BUTTON_NEUTRAL);

            if (positive != null) positive.setTextColor(NEON);
            if (negative != null) negative.setTextColor(NEON);
            if (neutral != null) neutral.setTextColor(NEON);

            if (dialog.getListView() != null) {
                dialog.getListView().setBackgroundColor(PANEL2);

                dialog.getListView().setDivider(
                        new android.graphics.drawable.ColorDrawable(
                                Color.rgb(0, 90, 110)));

                dialog.getListView().setDividerHeight(dp(1));
            }
        });
    }

    private void show(String title, String message) {
        AlertDialog dialog = zaaxDialog(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .create();

        styleDialog(dialog);
        dialog.show();
    }

    // ZAAX CUSTOM TOAST

    private void zaaxToast(String message) {
        try {
            View decorView = getWindow().getDecorView();

            if (!(decorView instanceof ViewGroup)) return;

            ViewGroup decor = (ViewGroup) decorView;

            TextView toastView = text(message, 12, NEON, true);
            toastView.setGravity(Gravity.CENTER);
            toastView.setPadding(
                    dp(20), dp(13), dp(20), dp(13));
            toastView.setBackground(outline(PANEL2, 25, NEON));
            toastView.setElevation(dp(12));

            FrameLayout.LayoutParams params =
                    new FrameLayout.LayoutParams(
                            -2, -2,
                            Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);

            params.setMargins(dp(20), 0, dp(20), dp(85));

            decor.addView(toastView, params);

            toastView.setAlpha(0f);
            toastView.animate()
                    .alpha(1f)
                    .setDuration(180)
                    .start();

            handler.postDelayed(() -> {
                if (toastView.getParent() != null) {
                    toastView.animate()
                            .alpha(0f)
                            .setDuration(180)
                            .withEndAction(() -> {
                                if (toastView.getParent() != null) {
                                    decor.removeView(toastView);
                                }
                            })
                            .start();
                }
            }, 1800);

        } catch (Exception ignored) {
        }
    }

    // LIVE DASHBOARD

    private void updateDashboard() {
        try {
            updateCpu();
            updateRam();
            updateStorage();
            updateNetwork();
        } catch (Exception ignored) {}
    }

    private void updateCpu() {
        if (cpuValue == null || cpuDetail == null) return;

        try {
            long current = readCpuFrequency(
                    "/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq");

            long maximum = readCpuFrequency(
                    "/sys/devices/system/cpu/cpu0/cpufreq/scaling_max_freq");

            if (current > 0) {
                cpuValue.setText(String.format(
                        Locale.US, "%.2f GHz",
                        current / 1000000.0));

                if (maximum > 0) {
                    cpuDetail.setText(String.format(
                            Locale.US,
                            "Maximum reported: %.2f GHz",
                            maximum / 1000000.0));
                } else {
                    cpuDetail.setText(
                            "Current frequency • CPU 0");
                }
            } else {
                cpuValue.setText("N/A");
                cpuDetail.setText(
                        "Frequency unavailable on this device");
            }

        } catch (Exception e) {
            cpuValue.setText("N/A");
            cpuDetail.setText("CPU frequency unavailable");
        }
    }

    private long readCpuFrequency(String path) {
        try (BufferedReader reader =
                     new BufferedReader(new FileReader(path))) {

            String value = reader.readLine();

            if (value != null) {
                return Long.parseLong(value.trim());
            }

        } catch (Exception ignored) {}

        return 0;
    }

    private void updateRam() {
        if (ramValue == null || ramDetail == null || ramBar == null) {
            return;
        }

        ActivityManager manager = (ActivityManager)
                getSystemService(ACTIVITY_SERVICE);

        if (manager == null) return;

        ActivityManager.MemoryInfo memory =
                new ActivityManager.MemoryInfo();

        manager.getMemoryInfo(memory);

        long total = memory.totalMem;
        long available = memory.availMem;
        long used = Math.max(0, total - available);

        int percent = total > 0
                ? (int) (used * 100 / total) : 0;

        ramValue.setText(percent + "%");

        ramDetail.setText(
                formatGB(used) + " used  /  "
                        + formatGB(total) + " total");

        ramBar.setProgress(percent);
    }

    private void updateStorage() {
        if (storageValue == null || storageDetail == null
                || storageBar == null) return;

        try {
            StatFs stat = new StatFs(
                    Environment.getDataDirectory().getPath());

            long total = stat.getTotalBytes();
            long free = stat.getAvailableBytes();
            long used = Math.max(0, total - free);

            int percent = total > 0
                    ? (int) (used * 100 / total) : 0;

            storageValue.setText(percent + "%");

            storageDetail.setText(
                    formatGB(used) + " used  / "
                            + formatGB(total) + " total");

            storageBar.setProgress(percent);

        } catch (Exception e) {
            storageValue.setText("N/A");
            storageDetail.setText(
                    "Storage information unavailable");
        }
    }

    private void updateNetwork() {
        if (networkValue == null || networkStatus == null) return;

        try {
            ConnectivityManager manager = (ConnectivityManager)
                    getSystemService(CONNECTIVITY_SERVICE);

            if (manager == null) return;

            Network network = manager.getActiveNetwork();

            NetworkCapabilities capabilities =
                    manager.getNetworkCapabilities(network);

            boolean connected = capabilities != null
                    && capabilities.hasCapability(
                    NetworkCapabilities.NET_CAPABILITY_INTERNET);

            if (connected) {
                networkStatus.setText("CONNECTED");
                networkValue.setText("NETWORK ONLINE");
            } else {
                networkStatus.setText("OFFLINE");
                networkValue.setText("NO CONNECTION");
            }

        } catch (Exception e) {
            networkStatus.setText("UNKNOWN");
            networkValue.setText("NETWORK UNAVAILABLE");
        }
    }

    // UI COMPONENTS

    private Button featureButton(String icon, String name) {
        Button button = new Button(this);

        button.setText(icon + "  " + name);
        button.setTextColor(WHITE);
        button.setTextSize(11);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(5), 0, dp(5), 0);
        button.setBackground(outline(PANEL2, 16, NEON));
        button.setOnClickListener(v -> runFeature(name));

        return button;
    }

    private void addSection(LinearLayout parent,
                            String title, String subtitle) {
        parent.addView(text("▌ " + title, 16, NEON, true));
        addSpace(parent, 4);
        parent.addView(text(subtitle, 11, MUTED, false));
    }

    private LinearLayout card(int color) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackground(outline(
                color, 22, Color.rgb(0, 105, 125)));

        return layout;
    }

    private TextView text(String value, int size,
                          int color, boolean bold) {
        TextView view = new TextView(this);

        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.DEFAULT,
                bold ? Typeface.BOLD : Typeface.NORMAL);

        return view;
    }

    private ProgressBar progressBar() {
        ProgressBar bar = new ProgressBar(
                this, null,
                android.R.attr.progressBarStyleHorizontal);

        bar.setMax(100);
        bar.setProgress(0);

        bar.setProgressTintList(
                ColorStateList.valueOf(NEON));

        bar.setProgressBackgroundTintList(
                ColorStateList.valueOf(
                        Color.rgb(15, 55, 65)));

        return bar;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();

        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(1), Color.rgb(0, 160, 180));

        return drawable;
    }

    private GradientDrawable outline(int color,
                                     int radius, int stroke) {
        GradientDrawable drawable = new GradientDrawable();

        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(1), stroke);

        return drawable;
    }

    private GradientDrawable outlineGradient(
            int color, int radius, int stroke) {

        GradientDrawable drawable = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{color, BG, PANEL2});

        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(1), stroke);

        return drawable;
    }

    private GradientDrawable transparentRound(int radius) {
        GradientDrawable drawable = new GradientDrawable();

        drawable.setColor(Color.TRANSPARENT);
        drawable.setCornerRadius(dp(radius));

        return drawable;
    }

    private void addSpace(LinearLayout parent, int height) {
        View space = new View(this);

        parent.addView(space,
                new LinearLayout.LayoutParams(1, dp(height)));
    }

    private void addHorizontalSpace(
            LinearLayout parent, int width) {

        View space = new View(this);

        parent.addView(space,
                new LinearLayout.LayoutParams(dp(width), 1));
    }

    private int dp(float value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private String formatGB(long bytes) {
        return String.format(Locale.US,
                "%.2f GB", bytes / 1073741824.0);
    }

    // FEATURES

    private void runFeature(String name) {
        switch (name) {
            case "ANTI LAG":
                antiLag();
                break;

            case "BOOST GAME":
                showGameChoices();
                break;

            case "BOOST PING":
                testPing();
                break;

            case "GAMING MONITOR":
                startGamingMonitor();
                break;

            case "FAST TOUCH":
                openSettings(Settings.ACTION_SETTINGS);
                break;

            case "REFRESH RATE":
                refreshInfo();
                break;

            case "DEVICE INFO":
                deviceInfo();
                break;

            case "CPU INFO":
                cpuInfo();
                break;

            case "RESOLUTION":
                resolutionInfo();
                break;

            case "STORAGE INFO":
                storageInfo();
                break;
        }
    }

    private void showGameChoices() {
        if (gameNames.isEmpty()) {
            show("ZAAX GAME BOOSTER",
                    "Belum ada game di Game Library.\n"
                            + "Tambahkan game terlebih dahulu.");
            return;
        }

        ArrayAdapter<String> adapter =
                new ArrayAdapter<String>(
                        this,
                        android.R.layout.select_dialog_item,
                        gameNames.toArray(new String[0])) {

            @Override
            public View getView(int position, View convertView,
                                ViewGroup parent) {

                TextView item = (TextView) super.getView(
                        position, convertView, parent);

                item.setTextColor(WHITE);
                item.setTextSize(15);
                item.setPadding(
                        dp(22), dp(14), dp(22), dp(14));

                return item;
            }
        };

        AlertDialog dialog = zaaxDialog("ZAAX GAME BOOSTER")
                .setAdapter(adapter,
                        (d, which) -> launchGame(which))
                .setNegativeButton("CLOSE", null)
                .create();

        styleDialog(dialog);
        dialog.show();
    }

    private void antiLag() {
        try {
            ActivityManager manager = (ActivityManager)
                    getSystemService(ACTIVITY_SERVICE);

            if (manager == null) {
                show("ANTI LAG", "Memory information unavailable.");
                return;
            }

            ActivityManager.MemoryInfo memory =
                    new ActivityManager.MemoryInfo();

            manager.getMemoryInfo(memory);

            long total = memory.totalMem / 1048576;
            long available = memory.availMem / 1048576;
            long used = Math.max(0, total - available);

            int percent = total > 0
                    ? (int) (available * 100 / total) : 0;

            String status = memory.lowMemory || percent < 15
                    ? "LOW MEMORY WARNING"
                    : percent < 30
                    ? "MEMORY MODERATE"
                    : "MEMORY AVAILABLE";

            show("ZAAX ANTI LAG",
                    "TOTAL RAM: " + total + " MB\n"
                            + "USED RAM: " + used + " MB\n"
                            + "AVAILABLE RAM: " + available + " MB\n"
                            + "AVAILABLE: " + percent + "%\n\n"
                            + "STATUS: " + status
                            + "\n\nTutup aplikasi yang tidak digunakan "
                            + "melalui pengaturan Android bila diperlukan.");

        } catch (Exception e) {
            show("ANTI LAG",
                    "Memory information unavailable.");
        }
    }

    private void testPing() {
        AlertDialog dialog = zaaxDialog("BOOST PING")
                .setMessage("Testing internet response...")
                .setPositiveButton("OK", null)
                .create();

        styleDialog(dialog);
        dialog.show();

        new Thread(() -> {
            long start = System.currentTimeMillis();
            String result;
            HttpURLConnection connection = null;

            try {
                URL url = new URL(
                        "https://www.google.com/generate_204");

                connection = (HttpURLConnection)
                        url.openConnection();

                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);

                int response = connection.getResponseCode();

                result = "INTERNET RESPONSE: "
                        + (System.currentTimeMillis() - start)
                        + " ms\nHTTP STATUS: " + response
                        + "\n\nIni bukan ping server game.";

            } catch (Exception e) {
                result = "Tes koneksi gagal atau timeout.";

            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }

            String output = result;

            runOnUiThread(() -> show("BOOST PING", output));

        }).start();
    }

    private void startGamingMonitor() {
        if (Build.VERSION.SDK_INT >= 23
                && !Settings.canDrawOverlays(this)) {

            AlertDialog dialog = zaaxDialog("MONITOR PERMISSION")
                    .setMessage(
                            "Izinkan ZAAX menampilkan panel monitor.")
                    .setPositiveButton("ALLOW", (d, w) -> {
                        Intent intent = new Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:" + getPackageName()));

                        startActivity(intent);
                    })
                    .setNegativeButton("CANCEL", null)
                    .create();

            styleDialog(dialog);
            dialog.show();
            return;
        }

        try {
            Intent service = new Intent(
                    this, MonitorService.class);

            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(service);
            } else {
                startService(service);
            }

            zaaxToast("MONITOR STARTING");

        } catch (Exception e) {
            show("MONITOR",
                    "Tidak dapat memulai monitor.");
        }
    }

    private void refreshInfo() {
        StringBuilder info = new StringBuilder();

        try {
            android.view.Display display =
                    getWindowManager().getDefaultDisplay();

            info.append("CURRENT REFRESH RATE: ")
                    .append(String.format(
                            Locale.US, "%.1f Hz",
                            display.getRefreshRate()));

            if (Build.VERSION.SDK_INT >= 23) {
                info.append("\n\nSUPPORTED MODES:");

                for (android.view.Display.Mode mode :
                        display.getSupportedModes()) {

                    info.append("\n")
                            .append(mode.getPhysicalWidth())
                            .append(" x ")
                            .append(mode.getPhysicalHeight())
                            .append(" - ")
                            .append(mode.getRefreshRate())
                            .append(" Hz");
                }
            }

        } catch (Exception e) {
            info.append("Information unavailable.");
        }

        show("REFRESH RATE", info.toString());
    }

    private void deviceInfo() {
        ActivityManager manager = (ActivityManager)
                getSystemService(ACTIVITY_SERVICE);

        if (manager == null) {
            show("DEVICE INFORMATION", "Information unavailable.");
            return;
        }

        ActivityManager.MemoryInfo memory =
                new ActivityManager.MemoryInfo();

        manager.getMemoryInfo(memory);

        show("DEVICE INFORMATION",
                "MODEL: " + Build.MODEL
                        + "\nBRAND: " + Build.BRAND
                        + "\nDEVICE: " + Build.DEVICE
                        + "\nANDROID: " + Build.VERSION.RELEASE
                        + "\nSDK: " + Build.VERSION.SDK_INT
                        + "\nTOTAL RAM: "
                        + memory.totalMem / 1048576 + " MB"
                        + "\nAVAILABLE RAM: "
                        + memory.availMem / 1048576 + " MB");
    }

    private void cpuInfo() {
        show("CPU INFORMATION",
                "PROCESSOR: " + Build.HARDWARE
                        + "\nDEVICE: " + Build.DEVICE
                        + "\nCPU CORES: "
                        + Runtime.getRuntime()
                        .availableProcessors()
                        + "\nARCHITECTURE: "
                        + Build.SUPPORTED_ABIS[0]
                        + "\n\nCPU CLOCK CONTROL IS RESTRICTED BY ANDROID.");
    }

    private void resolutionInfo() {
        int width = getResources()
                .getDisplayMetrics().widthPixels;

        int height = getResources()
                .getDisplayMetrics().heightPixels;

        float density = getResources()
                .getDisplayMetrics().density;

        show("RESOLUTION INFORMATION",
                "SCREEN WIDTH: " + width + " px"
                        + "\nSCREEN HEIGHT: " + height + " px"
                        + "\nDENSITY: "
                        + String.format(Locale.US, "%.2f", density));
    }

    private void storageInfo() {
        try {
            StatFs stat = new StatFs(
                    Environment.getDataDirectory().getPath());

            long total = stat.getTotalBytes();
            long free = stat.getAvailableBytes();

            show("STORAGE INFORMATION",
                    "TOTAL STORAGE: " + formatGB(total)
                            + "\nUSED STORAGE: "
                            + formatGB(total - free)
                            + "\nAVAILABLE STORAGE: "
                            + formatGB(free));

        } catch (Exception e) {
            show("STORAGE", "Information unavailable.");
        }
    }

    private void openSettings(String action) {
        try {
            startActivity(new Intent(action));

        } catch (Exception e) {
            zaaxToast("SETTINGS UNAVAILABLE");
        }
    }

    // LIFECYCLE

    @Override
    protected void onResume() {
        super.onResume();

        handler.removeCallbacks(updateTask);
        handler.post(updateTask);

        // Lanjutkan game otomatis setelah izin overlay diberikan.
        if (pendingGamePosition >= 0
                && (Build.VERSION.SDK_INT < 23
                || Settings.canDrawOverlays(this))) {

            final int position = pendingGamePosition;
            pendingGamePosition = -1;

            handler.postDelayed(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    launchGame(position);
                }
            }, 250);
        }
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(updateTask);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
