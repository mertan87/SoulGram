package org.telegram.ui;

import android.content.Context;
import android.content.DialogInterface;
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
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.AnimatedEmojiDrawable;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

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
            if (item.viewType == VIEW_TYPE_ROW && item.id == ROW_TURBO) {
                setTurbo(!isTurbo());
            } else if (item.viewType == VIEW_TYPE_ROW && item.id == ROW_CUSTOM_ACCENT) {
                showCustomAccentDialog();
            }
        });
        contentView.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        fragmentView = contentView;
        updateItems();
        return fragmentView;
    }

    private static final int ROW_TURBO = 1;
    private static final int ROW_CUSTOM_ACCENT = 2;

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

        static Item icons() {
            return new Item(VIEW_TYPE_ICONS);
        }

        static Item accents() {
            return new Item(VIEW_TYPE_ACCENTS);
        }
    }

    private void updateItems() {
        items.clear();
        items.add(Item.header(LocaleController.getString(R.string.SoulGramAppearance)));
        items.add(Item.icons());
        items.add(Item.info(LocaleController.getString(R.string.SoulGramIconInfo)));
        items.add(Item.header(LocaleController.getString(R.string.SoulGramAccent)));
        items.add(Item.accents());
        int saved = getSavedAccentColor();
        items.add(Item.row(ROW_CUSTOM_ACCENT, LocaleController.getString(R.string.SoulGramAccentCustom),
            saved != 0 ? String.format("#%06X", saved & 0xFFFFFF) : "—"));
        items.add(Item.info(LocaleController.getString(R.string.SoulGramAccentInfo)));
        items.add(Item.header(LocaleController.getString(R.string.SoulGramSpeed)));
        items.add(Item.row(ROW_TURBO, LocaleController.getString(R.string.SoulGramTurbo), null));
        items.add(Item.info(LocaleController.getString(R.string.SoulGramTurboInfo)));
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private int indexOfRow(int id) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).id == id && items.get(i).viewType == VIEW_TYPE_ROW) {
                return i;
            }
        }
        return -1;
    }

    private void updateTurboRow() {
        int index = indexOfRow(ROW_TURBO);
        if (index >= 0 && listView != null) {
            RecyclerView.ViewHolder holder = listView.findViewHolderForAdapterPosition(index);
            if (holder != null && holder.itemView instanceof TextCell) {
                ((TextCell) holder.itemView).setTextAndCheck(items.get(index).text, isTurbo(), index + 1 < items.size() && items.get(index + 1).viewType != VIEW_TYPE_INFO);
            }
        }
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
        updateTurboRow();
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
            } else {
                view = new AccentsCell(context);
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
                if (item.id == ROW_TURBO) {
                    cell.setTextAndCheck(item.text, isTurbo(), divider);
                } else {
                    cell.setTextAndValue(item.text, item.value, divider);
                }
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
