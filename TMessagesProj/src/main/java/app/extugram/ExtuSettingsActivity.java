package app.extugram;

import tw.nekomimi.nekogram.helpers.AppRestartHelper;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.CacheControlActivity;
import android.content.Intent;
import android.app.Activity;
import static org.telegram.messenger.LocaleController.getString;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.ThemeActivity;

import java.util.ArrayList;

import app.exteraless.settings.OpenExteraAyuMomentsActivity;
import tw.nekomimi.nekogram.NekoConfig;
import tw.nekomimi.nekogram.config.ConfigItem;
import tw.nekomimi.nekogram.settings.BaseNekoSettingsActivity;
import tw.nekomimi.nekogram.settings.GhostModeActivity;
import tw.nekomimi.nekogram.ui.cells.HeaderCell;
import xyz.nextalone.nagram.NaConfig;

/** Экран «Функции extugram»: быстрый доступ к функциям мода и сохранение кода в Избранное. */
public class ExtuSettingsActivity extends BaseNekoSettingsActivity {

    private static final int MAX_PARTS = 20;
    /** Свой тип ячейки: карточка с логотипом наверху экрана. */
    private static final int TYPE_HERO = 100;

    /** Раздел с переключателями: заголовок, пункты и необязательная подсказка (0, если её нет). */
    private static final class Section {
        final int header;
        final int info;
        final ConfigItem[] items;
        final int[] titles;

        Section(int header, int info, ConfigItem[] items, int[] titles) {
            this.header = header;
            this.info = info;
            this.items = items;
            this.titles = titles;
        }
    }

    private static final class Row {
        final int type;
        final int title;
        String text;
        ConfigItem item;
        int icon;
        boolean divider;
        Runnable action;

        Row(int type, int title) {
            this.type = type;
            this.title = title;
        }
    }

    private final ArrayList<Row> rows = new ArrayList<>();

    private static Section[] sections() {
        NaConfig na = NaConfig.INSTANCE;
        return new Section[]{
                new Section(R.string.ExtuChats, R.string.ExtuChatsInfo, new ConfigItem[]{
                        NekoConfig.unlimitedPinnedDialogs,
                        na.getEnableSaveDeletedMessages(),
                        na.getEnableSaveEditsHistory(),
                        NekoConfig.showSeconds,
                        na.getUnlimitedSavedGifs(),
                        NekoConfig.disableLinkPreviewByDefault,
                        NekoConfig.hideKeyboardOnChatScroll,
                        NekoConfig.openArchiveOnPull,
                        NekoConfig.ignoreBlocked,
                }, new int[]{
                        R.string.ExtuPins,
                        R.string.ExtuDeleted,
                        R.string.ExtuEdits,
                        R.string.ExtuSeconds,
                        R.string.ExtuGifs,
                        R.string.ExtuNoLinkPreview,
                        R.string.ExtuHideKeyboard,
                        R.string.ExtuArchivePull,
                        R.string.ExtuIgnoreBlocked,
                }),
                new Section(R.string.ExtuMenu, R.string.ExtuMenuInfo, new ConfigItem[]{
                        NekoConfig.showAddToSavedMessages,
                        NekoConfig.showMessageDetails,
                        NekoConfig.showRepeat,
                        na.getShowRepeatAsCopy(),
                        na.getShowNoQuoteForward(),
                        na.getShowCopyPhoto(),
                        NekoConfig.showViewHistory,
                }, new int[]{
                        R.string.ExtuMenuSave,
                        R.string.ExtuMenuDetails,
                        R.string.ExtuMenuRepeat,
                        R.string.ExtuMenuRepeatCopy,
                        R.string.ExtuMenuNoQuote,
                        R.string.ExtuMenuCopyPhoto,
                        R.string.ExtuMenuUserHistory,
                }),
                new Section(R.string.ExtuConfirm, 0, new ConfigItem[]{
                        NekoConfig.confirmAVMessage,
                        NekoConfig.askBeforeCall,
                        na.getConfirmAllLinks(),
                        na.getAskBeforeOpeningStory(),
                }, new int[]{
                        R.string.ExtuConfirmVoice,
                        R.string.ExtuConfirmCall,
                        R.string.ExtuConfirmLinks,
                        R.string.ExtuConfirmStory,
                }),
                new Section(R.string.ExtuMedia, 0, new ConfigItem[]{
                        NekoConfig.disableInstantCamera,
                        NekoConfig.disableProximityEvents,
                        na.getDontAutoPlayNextVoice(),
                        NekoConfig.disableVibration,
                }, new int[]{
                        R.string.ExtuNoInstantCamera,
                        R.string.ExtuNoProximity,
                        R.string.ExtuNoNextVoice,
                        R.string.ExtuNoVibration,
                }),
                new Section(R.string.ExtuClean, R.string.ExtuCleanInfo, new ConfigItem[]{
                        na.getDisableStories(),
                        na.getHideShareButtonInChannel(),
                        na.getHideGiftButtonInChannel(),
                        NekoConfig.disableTrending,
                        NekoConfig.dontSendGreetingSticker,
                        NekoConfig.hideSendAsChannel,
                }, new int[]{
                        R.string.ExtuNoStories,
                        R.string.ExtuNoShareButton,
                        R.string.ExtuNoGiftButton,
                        R.string.ExtuNoTrending,
                        R.string.ExtuNoGreeting,
                        R.string.ExtuNoSendAs,
                }),
        };
    }

    private static final String[][] THEMES = {
            {"Extugram", "Extugram"},
            {"Extugram Aurora", "Aurora"},
            {"Extugram Sunset", "Sunset"},
            {"Extugram Ocean", "Ocean"},
            {"Extugram Amoled", "Amoled"},
            {"Extugram Light", "Light"},
    };

    private Row add(int type, int title) {
        Row row = new Row(type, title);
        rows.add(row);
        addRow();
        return row;
    }

    private void addSwitch(ConfigItem item, int title, boolean divider) {
        Row row = add(TYPE_CHECK, title);
        row.item = item;
        row.divider = divider;
    }

    private void addThemeButton(String name, String label, boolean divider) {
        Row row = add(TYPE_TEXT, 0);
        row.text = label;
        row.icon = R.drawable.msg_theme;
        row.divider = divider;
        row.action = () -> applyExtuTheme(name);
    }

    private void addButton(int title, int icon, boolean divider, Runnable action) {
        Row row = add(TYPE_TEXT, title);
        row.icon = icon;
        row.divider = divider;
        row.action = action;
    }

    @Override
    protected void updateRows() {
        super.updateRows();
        rows.clear();

        add(TYPE_HERO, 0);
        add(TYPE_HEADER, R.string.ExtuDesign);
        for (int i = 0; i < THEMES.length; i++) {
            addThemeButton(THEMES[i][0], THEMES[i][1], true);
        }
        addButton(R.string.ExtuAllThemes, R.drawable.msg_background, true,
                () -> presentFragment(new ThemeActivity(ThemeActivity.THEME_TYPE_BASIC)));
        addButton(R.string.ExtuLook, R.drawable.msg_palette, false,
                () -> presentFragment(new app.exteraless.settings.OpenExteraAppearanceActivity()));
        add(TYPE_INFO_PRIVACY, R.string.ExtuDesignInfo);

        add(TYPE_HEADER, R.string.ExtuPrivacy);
        addSwitch(null, R.string.ExtuGhost, true);
        addSwitch(NekoConfig.hidePhone, R.string.ExtuHidePhone, true);
        addButton(R.string.ExtuGhostSettings, R.drawable.msg_secret, true,
                () -> presentFragment(new GhostModeActivity()));
        addButton(R.string.ExtuHistory, R.drawable.msg_delete, false,
                () -> presentFragment(new OpenExteraAyuMomentsActivity()));
        add(TYPE_INFO_PRIVACY, R.string.ExtuGhostInfo);

        for (Section section : sections()) {
            add(TYPE_HEADER, section.header);
            for (int i = 0; i < section.items.length; i++) {
                addSwitch(section.items[i], section.titles[i], i < section.items.length - 1);
            }
            if (section.info != 0) {
                add(TYPE_INFO_PRIVACY, section.info);
            } else {
                add(TYPE_SHADOW, 0);
            }
        }

        add(TYPE_HEADER, R.string.ExtuCode);
        addButton(R.string.ExtuSaveCode, R.drawable.msg_copy, true, this::askToSaveCode);
        addButton(R.string.ExtuOpenSaved, R.drawable.msg_saved, false, this::openSavedMessages);
        add(TYPE_INFO_PRIVACY, R.string.ExtuCodeInfo);

        add(TYPE_HEADER, R.string.ExtuApp);
        addButton(R.string.ExtuMyId, R.drawable.msg_copy, true, this::copyMyId);
        addButton(R.string.OpenExteraPlugins, R.drawable.msg_plugins, true,
                () -> presentFragment(new app.exteraless.plugins.ui.PluginsActivity()));
        addButton(R.string.ExtuClearCache, R.drawable.msg_clearcache, false,
                () -> presentFragment(new CacheControlActivity()));
        add(TYPE_INFO_PRIVACY, R.string.ExtuBadgeAbout);
    }

    @Override
    protected String getActionBarTitle() {
        return getString(R.string.ExtuFeatures);
    }

    @Override
    protected BaseListAdapter createAdapter(Context context) {
        return new ListAdapter(context);
    }

    @Override
    protected void onItemClick(View view, int position, float x, float y) {
        if (position < 0 || position >= rows.size()) {
            return;
        }
        Row row = rows.get(position);
        if (row.type == TYPE_TEXT) {
            row.action.run();
        } else if (row.type == TYPE_CHECK) {
            if (row.item == null) {
                NekoConfig.toggleGhostMode();
                ((TextCheckCell) view).setChecked(NekoConfig.isGhostModeActive());
                NotificationCenter.getInstance(UserConfig.selectedAccount)
                        .postNotificationName(NotificationCenter.mainUserInfoChanged);
                return;
            }
            ((TextCheckCell) view).setChecked(row.item.toggleConfigBool());
            if (row.item == NekoConfig.showSeconds) {
                LocaleController.getInstance().recreateFormatters();
            } else if (row.item == NaConfig.INSTANCE.getDisableStories()) {
                NaConfig.INSTANCE.getHideStoriesFromHeader().setConfigBool(row.item.Bool());
                showRestartHint();
            }
        }
    }

    private void showRestartHint() {
        if (getParentActivity() == null) {
            return;
        }
        BulletinFactory.of(this).createSimpleBulletin(R.raw.info, getString(R.string.OEAppearanceNeedRestart),
                getString(R.string.OEAppearanceRestartNow), () -> {
                    Activity activity = getParentActivity();
                    if (activity != null) {
                        AppRestartHelper.triggerRebirth(activity, new Intent(activity, LaunchActivity.class));
                    }
                }).show();
    }

    private void applyExtuTheme(String name) {
        Theme.ThemeInfo theme = Theme.getTheme(name);
        if (theme == null) {
            return;
        }
        Theme.turnOffAutoNight(this);
        Theme.switchThemeWithReveal(theme, false, -1, null);
        BulletinFactory.of(this).createSuccessBulletin(getString(R.string.ExtuThemeApplied)).show();
    }

    private static View createHero(Context context) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        GradientDrawable background = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF0A0D24, 0xFF1D2470, 0xFF5A2C96});
        background.setCornerRadius(AndroidUtilities.dp(24));
        card.setBackground(background);
        card.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(24), AndroidUtilities.dp(16), AndroidUtilities.dp(22));

        ImageView logo = new ImageView(context);
        logo.setImageResource(R.drawable.exteraless_icon);
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        logo.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), AndroidUtilities.dp(26));
            }
        });
        logo.setClipToOutline(true);
        card.addView(logo, LayoutHelper.createLinear(88, 88, Gravity.CENTER_HORIZONTAL));

        TextView title = new TextView(context);
        title.setText("Extugram");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 26);
        title.setTypeface(AndroidUtilities.bold());
        card.addView(title, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL, 0, 12, 0, 0));

        TextView subtitle = new TextView(context);
        subtitle.setText(getString(R.string.ExtuHeroSubtitle));
        subtitle.setTextColor(0xFFCBC8FF);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        subtitle.setGravity(Gravity.CENTER);
        card.addView(subtitle, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL, 0, 4, 0, 0));

        FrameLayout frame = new FrameLayout(context);
        frame.addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                Gravity.TOP, 12, 12, 12, 8));
        frame.setTag(RecyclerListView.TAG_NOT_SECTION);
        return frame;
    }

    private void openSavedMessages() {
        Bundle args = new Bundle();
        args.putLong("user_id", getUserConfig().getClientUserId());
        presentFragment(new ChatActivity(args));
    }

    private void copyMyId() {
        AndroidUtilities.addToClipboard(String.valueOf(getUserConfig().getClientUserId()));
        BulletinFactory.of(this).createSuccessBulletin(getString(R.string.ExtuIdCopied)).show();
    }

    private String readClipboard() {
        Context context = getParentActivity();
        if (context == null) {
            return "";
        }
        ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = clipboard == null ? null : clipboard.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) {
            return "";
        }
        CharSequence text = clip.getItemAt(0).coerceToText(context);
        return text == null ? "" : text.toString();
    }

    /** Режет текст на части не длиннее лимита сообщения, по возможности по переносам строк. */
    private static ArrayList<String> split(String text, int limit) {
        ArrayList<String> parts = new ArrayList<>();
        int start = 0;
        while (start < text.length()) {
            int end = Math.min(text.length(), start + limit);
            if (end < text.length()) {
                int newline = text.lastIndexOf('\n', end - 1);
                if (newline > start) {
                    end = newline + 1;
                } else if (Character.isHighSurrogate(text.charAt(end - 1))) {
                    end--;
                }
            }
            String part = text.substring(start, end);
            if (!part.trim().isEmpty()) {
                parts.add(part);
            }
            start = end;
        }
        return parts;
    }

    private void askToSaveCode() {
        if (getParentActivity() == null) {
            return;
        }
        int limit = Math.max(1024, getMessagesController().maxMessageLength);
        ArrayList<String> parts = split(readClipboard(), limit);
        if (parts.isEmpty()) {
            BulletinFactory.of(this).createErrorBulletin(getString(R.string.ExtuClipboardEmpty)).show();
            return;
        }
        if (parts.size() > MAX_PARTS) {
            BulletinFactory.of(this).createErrorBulletin(getString(R.string.ExtuCodeTooLong)).show();
            return;
        }
        String preview = parts.get(0);
        if (preview.length() > 300) {
            preview = preview.substring(0, 300) + "…";
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
        builder.setTitle(getString(R.string.ExtuSaveCode));
        builder.setMessage(LocaleController.formatString(R.string.ExtuSaveCodeConfirm, parts.size()) + "\n\n" + preview);
        builder.setPositiveButton(getString(R.string.ExtuSend), (dialog, which) -> sendCode(parts));
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void sendCode(ArrayList<String> parts) {
        long selfId = getUserConfig().getClientUserId();
        for (String part : parts) {
            // Сервер обрезает пробелы в конце, поэтому длину блока кода считаем уже без них.
            int end = part.length();
            while (end > 0 && Character.isWhitespace(part.charAt(end - 1))) {
                end--;
            }
            String text = part.substring(0, end);
            TLRPC.TL_messageEntityPre code = new TLRPC.TL_messageEntityPre();
            code.offset = 0;
            code.length = text.length();
            code.language = "";
            ArrayList<TLRPC.MessageEntity> entities = new ArrayList<>();
            entities.add(code);
            SendMessagesHelper.SendMessageParams params = SendMessagesHelper.SendMessageParams.of(text, selfId);
            params.entities = entities;
            params.searchLinks = false;
            getSendMessagesHelper().sendMessage(params);
        }
        BulletinFactory.of(this).createSuccessBulletin(getString(R.string.ExtuCodeSaved)).show();
    }

    private class ListAdapter extends BaseListAdapter {

        ListAdapter(Context context) {
            super(context);
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            if (viewType == TYPE_HERO) {
                View hero = createHero(mContext);
                hero.setLayoutParams(new RecyclerView.LayoutParams(RecyclerView.LayoutParams.MATCH_PARENT,
                        RecyclerView.LayoutParams.WRAP_CONTENT));
                return new RecyclerListView.Holder(hero);
            }
            return super.onCreateViewHolder(parent, viewType);
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position, boolean partial) {
            Row row = rows.get(position);
            switch (holder.getItemViewType()) {
                case TYPE_HEADER:
                    ((HeaderCell) holder.itemView).setText(getString(row.title));
                    break;
                case TYPE_CHECK: {
                    boolean checked = row.item == null ? NekoConfig.isGhostModeActive() : row.item.Bool();
                    ((TextCheckCell) holder.itemView).setTextAndCheck(getString(row.title), checked, row.divider);
                    break;
                }
                case TYPE_TEXT:
                    ((TextCell) holder.itemView).setTextAndIcon(row.text != null ? row.text : getString(row.title), row.icon, row.divider);
                    break;
                case TYPE_INFO_PRIVACY:
                    ((TextInfoPrivacyCell) holder.itemView).setText(getString(row.title));
                    break;
            }
        }

        @Override
        public int getItemViewType(int position) {
            return rows.get(position).type;
        }
    }
}
