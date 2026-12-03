package org.telegram.ui;

import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LiteMode;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.AppIconsSelectorCell;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextCheckCell2;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.AnimatedEmojiDrawable;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.utils.glass.GlassEngine;

import java.util.ArrayList;

public class SoulGramSettingsActivity extends BaseFragment {

    private RecyclerListView listView;
    private LinearLayoutManager layoutManager;
    private Adapter adapter;

    private static final int VIEW_TYPE_HEADER = 0;
    private static final int VIEW_TYPE_INFO = 1;
    private static final int VIEW_TYPE_ROW = 2;
    private static final int VIEW_TYPE_ICONS = 3;
    private static final int VIEW_TYPE_ACCENTS = 4;
    private static final int VIEW_TYPE_SWITCH = 5;
    private static final int VIEW_TYPE_HERO = 6;

    private static final int ROW_TURBO = 1;
    private static final int ROW_CUSTOM_ACCENT = 2;
    private static final int ROW_LIQUID_GLASS = 3;
    private static final int ROW_BLUR = 4;

    public static final int[] ACCENT_COLORS = new int[]{
        0xff22d3ee,
        0xff14b8a6,
        0xff3b82f6,
        0xff8b5cf6,
        0xffec4899,
        0xffef4444,
        0xfff59e0b,
        0xffa3e635,
        0xffe5e7eb
    };

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        simpleActionBar.setBackButtonImage(R.drawable.ic_ab_back);
        simpleActionBar.setTitle(LocaleController.getString(R.string.SoulGramSettings));
        simpleActionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });
        if (parentLayout != null && parentLayout.isRightLayout()) {
            simpleActionBar.setBackButtonImage(R.drawable.ic_ab_close);
        }

        FrameLayout contentView = new FrameLayout(context);
        contentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));

        listView = new RecyclerListView(context);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        listView.setLayoutManager(layoutManager = new LinearLayoutManager(context));
        listView.setAdapter(adapter = new Adapter());
        listView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        listView.setOnItemClickListener((view, position, x, y) -> {
            if (position < 0 || position >= items.size()) {
                return;
            }
            Item item = items.get(position);
            if (item.viewType == VIEW_TYPE_ROW && item.id == ROW_CUSTOM_ACCENT) {
                showCustomAccentDialog();
            } else if (item.viewType == VIEW_TYPE_SWITCH) {
                onSwitchClicked(item);
            }
        });
        contentView.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = contentView;
        updateItems();
        return fragmentView;
    }

    // ---------- items ----------

    private final ArrayList<Item> items = new ArrayList<>();

    private static class Item {
        int viewType;
        int id;
        CharSequence text;
        CharSequence value;

        Item(int viewType) {
            this.viewType = viewType;
        }

        static Item header(CharSequence text) {
            Item item = new Item(VIEW_TYPE_HEADER);
            item.text = text;
            return item;
        }

        static Item info(CharSequence text) {
            Item item = new Item(VIEW_TYPE_INFO);
            item.text = text;
            return item;
        }

        static Item row(int id, CharSequence text, CharSequence value) {
            Item item = new Item(VIEW_TYPE_ROW);
            item.id = id;
            item.text = text;
            item.value = value;
            return item;
        }

        static Item toggle(int id, CharSequence text) {
            Item item = new Item(VIEW_TYPE_SWITCH);
            item.id = id;
            item.text = text;
            return item;
        }

        static Item hero() {
            return new Item(VIEW_TYPE_HERO);
        }

        static Item icons() {
            return new Item(VIEW_TYPE_ICONS);
        }

        static Item accents() {
            return new Item(VIEW_TYPE_ACCENTS);
        }
    }

    private void updateItems() {
        items.clear();
        items.add(Item.hero());
        items.add(Item.header(LocaleController.getString(R.string.SoulGramAppearance)));
        items.add(Item.icons());
        items.add(Item.info(LocaleController.getString(R.string.SoulGramIconInfo)));
        items.add(Item.header(LocaleController.getString(R.string.SoulGramAccent)));
        items.add(Item.accents());
        int saved = getSavedAccentColor();
        items.add(Item.row(ROW_CUSTOM_ACCENT, LocaleController.getString(R.string.SoulGramAccentCustom),
            saved != 0 ? String.format("#%06X", saved & 0xFFFFFF) : "—"));
        items.add(Item.info(LocaleController.getString(R.string.SoulGramAccentInfo)));
        items.add(Item.header(LocaleController.getString(R.string.SoulGramGlass)));
        items.add(Item.toggle(ROW_LIQUID_GLASS, LocaleController.getString(R.string.SoulGramLiquidGlass)));
        items.add(Item.toggle(ROW_BLUR, LocaleController.getString(R.string.SoulGramBlurBg)));
        items.add(Item.info(LocaleController.getString(R.string.SoulGramGlassInfo)));
        items.add(Item.header(LocaleController.getString(R.string.SoulGramSpeed)));
        items.add(Item.toggle(ROW_TURBO, LocaleController.getString(R.string.SoulGramTurbo)));
        items.add(Item.info(LocaleController.getString(R.string.SoulGramTurboInfo)));
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private int indexOfRow(int id) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).id == id && items.get(i).viewType == VIEW_TYPE_SWITCH) {
                return i;
            }
        }
        return -1;
    }

    private boolean isSwitchEnabled(int id) {
        switch (id) {
            case ROW_TURBO:
                return isTurbo();
            case ROW_LIQUID_GLASS:
                return LiteMode.isEnabledSetting(LiteMode.FLAG_LIQUID_GLASS);
            case ROW_BLUR:
                return LiteMode.isEnabledSetting(LiteMode.FLAG_CHAT_BLUR);
        }
        return false;
    }

    private void onSwitchClicked(Item item) {
        if (item.id == ROW_TURBO) {
            setTurbo(!isTurbo());
            return;
        }
        final int flag;
        if (item.id == ROW_LIQUID_GLASS) {
            flag = LiteMode.FLAG_LIQUID_GLASS;
        } else if (item.id == ROW_BLUR) {
            flag = LiteMode.FLAG_CHAT_BLUR;
        } else {
            return;
        }
        final boolean value = !LiteMode.isEnabledSetting(flag);
        LiteMode.toggleFlag(flag, value);
        if (flag == LiteMode.FLAG_LIQUID_GLASS && value) {
            // liquid glass has nothing to blur without the background blur
            LiteMode.toggleFlag(LiteMode.FLAG_CHAT_BLUR, true);
        }
        LiteMode.savePreference();
        GlassEngine.getCurrentGlassSettings();
        updateItems();
    }

    // ---------- turbo ----------

    private boolean isTurbo() {
        return LiteMode.getValue(true) == LiteMode.PRESET_LOW;
    }

    private void setTurbo(boolean enabled) {
        LiteMode.setAllFlags(enabled ? LiteMode.PRESET_LOW : LiteMode.PRESET_HIGH);
        LiteMode.savePreference();
        AnimatedEmojiDrawable.updateAll();
        Theme.reloadWallpaper(true);
        GlassEngine.getCurrentGlassSettings();
        updateItems();
    }

    // ---------- accent ----------

    private static int getSavedAccentColor() {
        int color = MessagesController.getGlobalMainSettings().getInt("soulgram_accent_color", 0);
        if (color == 0) {
            Theme.ThemeInfo theme = Theme.getActiveTheme();
            if (theme != null) {
                Theme.ThemeAccent accent = theme.getAccent(false);
                if (accent != null) {
                    color = accent.accentColor;
                }
            }
        }
        if (color == 0) {
            color = ACCENT_COLORS[0];
        }
        return color;
    }

    private void applyAccent(int color) {
        Theme.ThemeInfo theme = Theme.getActiveTheme();
        if (theme == null) {
            return;
        }
        Theme.ThemeAccent accent = theme.getAccent(false);
        if (accent == null) {
            return;
        }
        if (accent.id < 100) {
            // never mutate a preset accent shared by every install, copy it first
            accent = theme.getAccent(true);
        }
        if (accent == null) {
            return;
        }
        accent.accentColor = color;
        accent.accentColor2 = 0;
        accent.myMessagesAccentColor = color;
        accent.myMessagesGradientAccentColor1 = color;
        accent.myMessagesGradientAccentColor2 = 0;
        accent.myMessagesGradientAccentColor3 = 0;
        accent.myMessagesAnimated = false;
        MessagesController.getGlobalMainSettings().edit().putInt("soulgram_accent_color", color).apply();
        Theme.saveThemeAccents(theme, true, false, false, false);
        Theme.refreshThemeColors(true, true);
        try {
            Theme.switchThemeWithReveal(theme, Theme.isCurrentThemeNight(), accent.id, null);
        } catch (Throwable ignore) {
        }
        updateItems();
    }

    private static int parseHexColor(String value) {
        if (value == null) {
            return 0;
        }
        String s = value.trim();
        if (s.startsWith("#")) {
            s = s.substring(1);
        }
        if (s.length() != 6) {
            return 0;
        }
        try {
            return Integer.parseInt(s, 16) | 0xff000000;
        } catch (Exception e) {
            return 0;
        }
    }

    private void showCustomAccentDialog() {
        if (getParentActivity() == null) {
            return;
        }
        final EditText input = new EditText(getParentActivity());
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setHint("#22D3EE");
        input.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        int saved = getSavedAccentColor();
        if (saved != 0) {
            input.setText(String.format("#%06X", saved & 0xFFFFFF));
            input.setSelection(input.getText().length());
        }

        FrameLayout container = new FrameLayout(getParentActivity());
        int pad = AndroidUtilities.dp(24);
        container.setPadding(pad, AndroidUtilities.dp(8), pad, 0);
        container.addView(input, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(LocaleController.getString(R.string.SoulGramAccentCustom));
        builder.setView(container);
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        builder.setPositiveButton(LocaleController.getString(R.string.OK), null);
        final AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> {
            View button = dialog.getButton(DialogInterface.BUTTON_POSITIVE);
            if (button != null) {
                button.setOnClickListener(v -> {
                    int color = parseHexColor(input.getText().toString());
                    if (color == 0) {
                        input.setHintTextColor(0xffff5252);
                        input.setHint(LocaleController.getString(R.string.SoulGramAccentInvalid));
                        return;
                    }
                    dialog.dismiss();
                    applyAccent(color);
                });
            }
        });
        showDialog(dialog);
    }

    // ---------- liquid glass hero ----------

    private class HeroCell extends FrameLayout {

        private final AppIconsSelectorCell.AdaptiveIconImageView iconView;
        private final TextView titleView;
        private final TextView subtitleView;
        private final LinearLayout chips;

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Path path = new Path();

        HeroCell(Context context) {
            super(context);
            setWillNotDraw(false);
            setMinimumHeight(AndroidUtilities.dp(180));

            iconView = new AppIconsSelectorCell.AdaptiveIconImageView(context);
            iconView.setPadding(AndroidUtilities.dp(6));
            addView(iconView, LayoutHelper.createFrame(56, 56, Gravity.LEFT | Gravity.TOP, 30, 32, 0, 0));

            titleView = new TextView(context);
            titleView.setText("SoulGram");
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 23);
            titleView.setTypeface(Typeface.DEFAULT_BOLD);
            titleView.setTextColor(0xffffffff);
            titleView.setShadowLayer(AndroidUtilities.dp(8), 0, AndroidUtilities.dp(1), 0x66000000);
            addView(titleView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP, 100, 34, 24, 0));

            subtitleView = new TextView(context);
            subtitleView.setText(LocaleController.getString(R.string.SoulGramHeroSubtitle));
            subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
            subtitleView.setLetterSpacing(0.14f);
            subtitleView.setAllCaps(true);
            subtitleView.setTextColor(0x99ffffff);
            addView(subtitleView, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP, 101, 64, 24, 0));

            chips = new LinearLayout(context);
            chips.setOrientation(LinearLayout.HORIZONTAL);
            chips.setGravity(Gravity.CENTER_VERTICAL);
            addView(chips, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP, 30, 128, 30, 0));
        }

        private void bind() {
            final int accent = getSavedAccentColor();
            LauncherIconController.LauncherIcon current = LauncherIconController.LauncherIcon.DEFAULT;
            for (LauncherIconController.LauncherIcon icon : LauncherIconController.LauncherIcon.values()) {
                if (LauncherIconController.isEnabled(icon)) {
                    current = icon;
                    break;
                }
            }
            iconView.setImageResource(current.background);
            iconView.setForeground(current.foreground);

            chips.removeAllViews();
            chips.addView(createChip(accent, String.format("#%06X", accent & 0xFFFFFF), true));

            final boolean glass = LiteMode.isEnabledSetting(LiteMode.FLAG_LIQUID_GLASS);
            chips.addView(createChip(glass ? 0xff34d399 : 0x66ffffff,
                LocaleController.getString(R.string.SoulGramLiquidGlass), glass));
            if (isTurbo()) {
                chips.addView(createChip(0xfffbbf24, LocaleController.getString(R.string.SoulGramTurbo), true));
            }
            invalidate();
        }

        private View createChip(int dotColor, String text, boolean filled) {
            Context context = getContext();

            LinearLayout chip = new LinearLayout(context);
            chip.setOrientation(LinearLayout.HORIZONTAL);
            chip.setGravity(Gravity.CENTER_VERTICAL);

            GradientDrawable background = new GradientDrawable();
            background.setShape(GradientDrawable.RECTANGLE);
            background.setCornerRadius(AndroidUtilities.dp(100));
            background.setColor(filled ? 0x24ffffff : 0x12ffffff);
            background.setStroke(AndroidUtilities.dp(1), 0x2effffff);
            chip.setBackground(background);
            chip.setPadding(AndroidUtilities.dp(10), AndroidUtilities.dp(5), AndroidUtilities.dp(12), AndroidUtilities.dp(5));

            View dot = new View(context);
            GradientDrawable dotShape = new GradientDrawable();
            dotShape.setShape(GradientDrawable.OVAL);
            dotShape.setColor(dotColor);
            dot.setBackground(dotShape);
            chip.addView(dot, LayoutHelper.createLinear(7, 7, Gravity.CENTER_VERTICAL, 0, 0, 6, 0));

            TextView label = new TextView(context);
            label.setText(text);
            label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
            label.setSingleLine(true);
            label.setTextColor(0xd9ffffff);
            chip.addView(label, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT);
            lp.rightMargin = AndroidUtilities.dp(8);
            chip.setLayoutParams(lp);
            return chip;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            final int w = getWidth();
            final int h = getHeight();
            if (w == 0 || h == 0) {
                return;
            }
            final float inset = AndroidUtilities.dp(16);
            final float top = AndroidUtilities.dp(8);
            final float radius = AndroidUtilities.dp(28);
            rect.set(inset, top, w - inset, h - AndroidUtilities.dp(14));

            final int accent = getSavedAccentColor();

            final int save = canvas.save();
            path.reset();
            path.addRoundRect(rect, radius, radius, Path.Direction.CW);
            canvas.clipPath(path);

            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(rect.left, rect.top, rect.right, rect.bottom,
                0x66000000, 0x26000000, Shader.TileMode.CLAMP));
            canvas.drawRect(rect, paint);

            paint.setShader(new RadialGradient(rect.right - AndroidUtilities.dp(28), rect.top + AndroidUtilities.dp(18),
                w * 0.55f, new int[]{withAlpha(accent, 0x8a), withAlpha(accent, 0x00)},
                null, Shader.TileMode.CLAMP));
            canvas.drawRect(rect, paint);

            paint.setShader(new RadialGradient(rect.left + AndroidUtilities.dp(16), rect.bottom,
                w * 0.62f, new int[]{withAlpha(accent, 0x59), withAlpha(accent, 0x00)},
                null, Shader.TileMode.CLAMP));
            canvas.drawRect(rect, paint);

            paint.setShader(null);
            canvas.restoreToCount(save);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(AndroidUtilities.dp(1));
            paint.setColor(0x33ffffff);
            canvas.drawRoundRect(rect, radius, radius, paint);

            // the light that catches the top edge of the glass
            paint.setStrokeWidth(AndroidUtilities.dp(1));
            paint.setShader(new LinearGradient(rect.left, rect.top, rect.right, rect.top,
                0x00ffffff, 0x80ffffff, Shader.TileMode.CLAMP));
            rect.inset(AndroidUtilities.dp(1), AndroidUtilities.dp(1));
            canvas.drawRoundRect(rect, radius - AndroidUtilities.dp(1), radius - AndroidUtilities.dp(1), paint);
            rect.inset(-AndroidUtilities.dp(1), -AndroidUtilities.dp(1));

            paint.setShader(null);
            paint.setStyle(Paint.Style.FILL);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            super.onMeasure(widthSpec, heightSpec);
            int minH = AndroidUtilities.dp(180);
            if (getMeasuredHeight() < minH) {
                setMeasuredDimension(getMeasuredWidth(), minH);
            }
        }

        private int withAlpha(int color, int alpha) {
            return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
        }
    }

    // ---------- icons ----------

    private class IconsCell extends FrameLayout {
        private final LinearLayout row;

        IconsCell(Context context) {
            super(context);
            setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            HorizontalScrollView scroll = new HorizontalScrollView(context);
            scroll.setHorizontalScrollBarEnabled(false);
            row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(12), AndroidUtilities.dp(12), AndroidUtilities.dp(8));
            scroll.addView(row, new HorizontalScrollView.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            addView(scroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            rebuild();
        }

        private void rebuild() {
            row.removeAllViews();
            for (LauncherIconController.LauncherIcon icon : LauncherIconController.LauncherIcon.values()) {
                row.addView(createIconView(icon), LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL, 0, 0, 10, 0));
            }
        }

        private View createIconView(LauncherIconController.LauncherIcon icon) {
            Context context = getContext();
            final boolean selected = LauncherIconController.isEnabled(icon);

            LinearLayout item = new LinearLayout(context);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);

            AppIconsSelectorCell.AdaptiveIconImageView imageView = new AppIconsSelectorCell.AdaptiveIconImageView(context);
            imageView.setPadding(AndroidUtilities.dp(8));
            imageView.setImageResource(icon.background);
            imageView.setForeground(icon.foreground);
            GradientDrawable outline = new GradientDrawable();
            outline.setShape(GradientDrawable.RECTANGLE);
            outline.setCornerRadius(AndroidUtilities.dp(AppIconsSelectorCell.ICONS_ROUND_RADIUS));
            outline.setColor(0x00000000);
            outline.setStroke(AndroidUtilities.dp(2), selected ? Theme.getColor(Theme.key_windowBackgroundWhiteValueText) : 0x00000000);
            imageView.setBackground(outline);
            item.addView(imageView, LayoutHelper.createLinear(58, 58, Gravity.CENTER_HORIZONTAL));

            TextView title = new TextView(context);
            title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            title.setSingleLine(true);
            title.setText(LocaleController.getString(icon.title));
            title.setTextColor(selected ? Theme.getColor(Theme.key_windowBackgroundWhiteValueText) : Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            item.addView(title, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 4, 0, 0));

            item.setOnClickListener(v -> {
                LauncherIconController.setIcon(icon);
                rebuild();
                if (adapter != null) {
                    adapter.notifyDataSetChanged();
                }
            });
            return item;
        }
    }

    // ---------- accents ----------

    private class AccentsCell extends FrameLayout {
        private final LinearLayout row;

        AccentsCell(Context context) {
            super(context);
            setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            HorizontalScrollView scroll = new HorizontalScrollView(context);
            scroll.setHorizontalScrollBarEnabled(false);
            row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(AndroidUtilities.dp(18), AndroidUtilities.dp(14), AndroidUtilities.dp(18), AndroidUtilities.dp(14));
            scroll.addView(row, new HorizontalScrollView.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            addView(scroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            rebuild();
        }

        private void rebuild() {
            row.removeAllViews();
            int current = getSavedAccentColor();
            for (int color : ACCENT_COLORS) {
                View swatch = new View(getContext());
                GradientDrawable shape = new GradientDrawable();
                shape.setShape(GradientDrawable.OVAL);
                shape.setColor(color);
                boolean selected = (current | 0xff000000) == color;
                shape.setStroke(AndroidUtilities.dp(selected ? 3 : 1), selected ? Theme.getColor(Theme.key_windowBackgroundWhiteValueText) : 0x33ffffff);
                swatch.setBackground(shape);
                swatch.setOnClickListener(v -> applyAccent(color));
                row.addView(swatch, LayoutHelper.createLinear(36, 36, Gravity.CENTER_VERTICAL, 0, 0, 14, 0));
            }
        }
    }

    // ---------- adapter ----------

    private class Adapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            Context context = parent.getContext();
            View view;
            if (viewType == VIEW_TYPE_HEADER) {
                view = new HeaderCell(context);
            } else if (viewType == VIEW_TYPE_INFO) {
                view = new TextInfoPrivacyCell(context);
            } else if (viewType == VIEW_TYPE_ROW) {
                view = new TextCell(context);
            } else if (viewType == VIEW_TYPE_ICONS) {
                view = new IconsCell(context);
            } else if (viewType == VIEW_TYPE_ACCENTS) {
                view = new AccentsCell(context);
            } else if (viewType == VIEW_TYPE_SWITCH) {
                view = new TextCheckCell2(context);
            } else {
                view = new HeroCell(context);
            }
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            if (position < 0 || position >= items.size()) {
                return;
            }
            Item item = items.get(position);
            int viewType = holder.getItemViewType();
            if (viewType == VIEW_TYPE_HEADER) {
                HeaderCell cell = (HeaderCell) holder.itemView;
                cell.setText(item.text);
                cell.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            } else if (viewType == VIEW_TYPE_INFO) {
                TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                cell.setText(item.text);
                cell.setBackground(null);
            } else if (viewType == VIEW_TYPE_ROW) {
                TextCell cell = (TextCell) holder.itemView;
                cell.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                boolean divider = position + 1 < items.size() && items.get(position + 1).viewType != VIEW_TYPE_INFO;
                cell.setTextAndValue(item.text, item.value, divider);
            } else if (viewType == VIEW_TYPE_SWITCH) {
                TextCheckCell2 cell = (TextCheckCell2) holder.itemView;
                cell.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                boolean divider = position + 1 < items.size() && items.get(position + 1).viewType != VIEW_TYPE_INFO;
                cell.setTextAndCheck(item.text.toString(), isSwitchEnabled(item.id), divider, false);
            } else if (viewType == VIEW_TYPE_HERO) {
                ((HeroCell) holder.itemView).bind();
            }
        }

        @Override
        public int getItemViewType(int position) {
            return items.get(position).viewType;
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }

    @Override
    protected RecyclerListView getListViewForSimpleGlass() {
        return listView;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        LiteMode.savePreference();
        Theme.reloadWallpaper(true);
    }
}
