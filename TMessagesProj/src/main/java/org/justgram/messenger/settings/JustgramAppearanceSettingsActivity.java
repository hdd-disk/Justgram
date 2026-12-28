package org.justgram.messenger.settings;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.widget.FrameLayout;

import com.exteragram.messenger.preferences.appearance.AppNavigationPreferencesActivity;
import com.exteragram.messenger.utils.ui.PopupUtils;

import org.justgram.messenger.JustgramConfig;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.INavigationLayout;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.IconBackgroundColors;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.MainTabsActivity;
import org.telegram.ui.SettingsActivity;

import java.util.ArrayList;
import java.util.List;

public class JustgramAppearanceSettingsActivity extends BaseFragment {
    private UniversalRecyclerView listView;

    private final static int ID_HIDE_BOTTOM_TABS_SUBTITLES = 1;
    private final static int ID_SECTIONS_SEPARATED_HEADERS = 2;

    private final static int ID_ADAPTIVE_CHAT_TITLE = 3;
    private final static int ID_HIDE_CALL_BUTTON = 4;
    private final static int ID_APP_NAVIGATION_SETTINGS = 5;
    private final static int ID_CHAT_LIST_TITLE = 6;
    private final static int ID_MD3_SETTINGS = 7;
    private final static int ID_IOS_MESSAGE_INPUT_FIELD = 8;

    private final static int TITLE_MODE_DEFAULT = 0;
    private final static int TITLE_MODE_CUSTOM = 1;
    private final static int TITLE_MODE_NAME = 2;
    private final static int TITLE_MODE_USERNAME = 3;
    private final static int TITLE_MODE_CHATS = 4;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(getString(R.string.JustgramSettingsAppearance));

        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        FrameLayout frameLayout = new FrameLayout(context);
        frameLayout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        fragmentView = frameLayout;

        listView = new UniversalRecyclerView(this, this::fillItems, (item, view, position, x, y) -> onClick(item, view), null);
        listView.setSections();
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        listView.adapter.update(false);
        actionBar.setAdaptiveBackground(listView);

        return fragmentView;
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        adapter.whiteSectionStart();
        items.add(UItem.asCheck(ID_HIDE_BOTTOM_TABS_SUBTITLES, getString(R.string.HideBottomTabsSubtitles)).setChecked(JustgramConfig.hideTabsSubtitles));
        items.add(UItem.asCheck(ID_SECTIONS_SEPARATED_HEADERS, getString(R.string.SeparateHeaders)).setChecked(JustgramConfig.sectionsSeparatedHeaders));
        adapter.whiteSectionEnd();

        adapter.whiteSectionStart();
        items.add(UItem.asHeader(getString(R.string.LiquidGlassOpacity)));
        items.add(UItem.asIntSlideView(
                1,
                0, (int) ((1f - JustgramConfig.liquidGlassOpacity) * 100), 100,
                val -> val + "%",
                val -> {
                    JustgramConfig.liquidGlassOpacity = 1f - (val / 100f);
                    JustgramConfig.saveConfig();
                    if (parentLayout != null) {
                        parentLayout.rebuildAllFragmentViews(true, true);
                    }
                }
        ));
        adapter.whiteSectionEnd();

        items.add(UItem.asShadow(null));

        adapter.whiteSectionStart();
        items.add(UItem.asSettingsCell(ID_CHAT_LIST_TITLE, getString(R.string.ChatListTitle), getChatListTitleValue()));
        items.add(UItem.asShadow(null));

        items.add(UItem.asCheck(ID_ADAPTIVE_CHAT_TITLE, getString(R.string.AdaptiveChatTitle)).setChecked(JustgramConfig.adaptiveChatTitle));
        items.add(UItem.asCheck(ID_HIDE_CALL_BUTTON, getString(R.string.HideCallButton)).setChecked(JustgramConfig.hideCallButton));
        items.add(UItem.asCheck(ID_IOS_MESSAGE_INPUT_FIELD, getString(R.string.iOSMessageInputField)).setChecked(JustgramConfig.iOSMessageInputField));
        adapter.whiteSectionEnd();

        items.add(UItem.asShadow(JustgramConfig.iOSMessageInputField ? getString(R.string.iOSMessageInputFieldNotice) : null));

        adapter.whiteSectionStart();
        items.add(SettingsActivity.SettingCell.Factory.of(ID_APP_NAVIGATION_SETTINGS, IconBackgroundColors.BLUE.top, IconBackgroundColors.BLUE.bottom, R.drawable.msg_list, getString(R.string.AppNavigation), null));
        items.add(SettingsActivity.SettingCell.Factory.of(ID_MD3_SETTINGS, IconBackgroundColors.PURPLE.top, IconBackgroundColors.PURPLE.bottom, R.drawable.msg_theme, getString(R.string.MD3Settings), null));
        adapter.whiteSectionEnd();
    }

    private void onClick(UItem item, View view) {
        switch (item.id) {
            case ID_HIDE_BOTTOM_TABS_SUBTITLES:
                JustgramConfig.hideTabsSubtitles = !JustgramConfig.hideTabsSubtitles;
                JustgramConfig.saveConfig();
                listView.adapter.update(true);

                if (LaunchActivity.instance != null) {
                    INavigationLayout navigationLayout = LaunchActivity.instance.getActionBarLayout();
                    if (navigationLayout != null) {
                        List<BaseFragment> fragments = navigationLayout.getFragmentStack();
                        for (BaseFragment fragment : fragments) {
                            if (fragment instanceof MainTabsActivity) {
                                ((MainTabsActivity) fragment).updateBottomTabsLayout();
                            }
                        }
                    }
                }
                break;
            case ID_SECTIONS_SEPARATED_HEADERS:
                JustgramConfig.sectionsSeparatedHeaders = !JustgramConfig.sectionsSeparatedHeaders;
                JustgramConfig.saveConfig();
                listView.adapter.update(true);
                break;
            case ID_ADAPTIVE_CHAT_TITLE:
                JustgramConfig.adaptiveChatTitle = !JustgramConfig.adaptiveChatTitle;
                JustgramConfig.saveConfig();
                listView.adapter.update(true);
                break;
            case ID_CHAT_LIST_TITLE:
                showChatListTitleDialog();
                break;
            case ID_HIDE_CALL_BUTTON:
                JustgramConfig.hideCallButton = !JustgramConfig.hideCallButton;
                JustgramConfig.saveConfig();
                listView.adapter.update(true);
                if (parentLayout != null) {
                    parentLayout.rebuildAllFragmentViews(true, true);
                }
                break;
            case ID_IOS_MESSAGE_INPUT_FIELD:
                JustgramConfig.iOSMessageInputField = !JustgramConfig.iOSMessageInputField;
                JustgramConfig.saveConfig();
                listView.adapter.update(true);
                if (parentLayout != null) {
                    parentLayout.rebuildAllFragmentViews(true, true);
                }
                break;
            case ID_APP_NAVIGATION_SETTINGS:
                presentFragment(new AppNavigationPreferencesActivity());
                break;
            case ID_MD3_SETTINGS:
                presentFragment(new JustgramMD3SettingsActivity());
                break;
        }
    }

    private CharSequence getChatListTitleValue() {
        switch (JustgramConfig.chatListTitleMode) {
            case TITLE_MODE_CUSTOM:
                return TextUtils.isEmpty(JustgramConfig.chatListTitleCustom)
                        ? getString(R.string.ChatListTitleCustom)
                        : JustgramConfig.chatListTitleCustom;
            case TITLE_MODE_NAME:
                return getString(R.string.ChatListTitleName);
            case TITLE_MODE_USERNAME:
                return getString(R.string.ChatListTitleUsername);
            case TITLE_MODE_CHATS:
                return getString(R.string.ChatListTitleChats);
            default:
                return getString(R.string.AppName);
        }
    }

    private void showChatListTitleDialog() {
        if (getParentActivity() == null) {
            return;
        }
        CharSequence[] items = new CharSequence[]{
                getString(R.string.AppName),
                getString(R.string.ChatListTitleCustom),
                getString(R.string.ChatListTitleName),
                getString(R.string.ChatListTitleUsername),
                getString(R.string.ChatListTitleChats)
        };
        PopupUtils.showDialog(items, getString(R.string.ChatListTitle), JustgramConfig.chatListTitleMode, getContext(), index -> {
            if (index == TITLE_MODE_CUSTOM) {
                showChatListTitleCustomDialog();
                return;
            }
            JustgramConfig.chatListTitleMode = index;
            JustgramConfig.saveConfig();
            notifyChatListTitleChanged();
            if (listView != null) {
                listView.adapter.update(true);
            }
        });
    }

    private void showChatListTitleCustomDialog() {
        AlertsCreator.createSimpleTextInputAlert(
                getContext(),
                this,
                getString(R.string.ChatListTitleCustom),
                null,
                null,
                JustgramConfig.chatListTitleCustom,
                64,
                getString(R.string.Save),
                null,
                result -> {
                    String value = result == null ? "" : result.trim();
                    if (TextUtils.isEmpty(value)) {
                        JustgramConfig.chatListTitleMode = TITLE_MODE_DEFAULT;
                        JustgramConfig.chatListTitleCustom = "";
                    } else {
                        JustgramConfig.chatListTitleCustom = value;
                        JustgramConfig.chatListTitleMode = TITLE_MODE_CUSTOM;
                    }
                    JustgramConfig.saveConfig();
                    notifyChatListTitleChanged();
                    if (listView != null) {
                        listView.adapter.update(false);
                    }
                });
    }

    private void notifyChatListTitleChanged() {
        getNotificationCenter().postNotificationName(NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_ALL);
    }
}
