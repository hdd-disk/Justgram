package org.justgram.messenger.settings;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

import org.justgram.messenger.JustgramConfig;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.video.VideoAds;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

public class JustgramIrritantsSettingsActivity extends BaseFragment {

    private final static int ID_DISABLE_ADS = 1;
    private final static int ID_HIDE_ASK_QUESTION = 2;
    private final static int ID_HIDE_TELEGRAM_FAQ = 3;
    private final static int ID_HIDE_TELEGRAM_FEATURES = 4;
    private final static int ID_HIDE_PRIVACY_POLICY = 5;
    private final static int ID_HIDE_PREMIUM = 6;
    private final static int ID_HIDE_STARS = 7;
    private final static int ID_HIDE_GRAM = 8;
    private final static int ID_HIDE_BUSINESS = 9;
    private final static int ID_HIDE_GIFT = 10;
    private final static int ID_HIDE_INPUT_GIFT = 11;
    private final static int ID_HIDE_PREMIUM_REACTIONS = 12;
    private final static int ID_HIDE_RECOMMENDED_STICKERS = 13;
    private final static int ID_HIDE_RECOMMENDED_EMOJI = 14;
    private final static int ID_HIDE_CHANNEL_GIFT = 15;
    private final static int ID_HIDE_PROFILE_GIFT = 16;
    private final static int ID_DISABLE_AI_EDIT = 17;

    private UniversalRecyclerView listView;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(LocaleController.getString(R.string.JustgramSettingsIrritants));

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

        listView = new UniversalRecyclerView(this, this::fillItems, (item, view, position, x, y) -> onClick(item), null);
        listView.setSections();
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        listView.adapter.update(false);
        actionBar.setAdaptiveBackground(listView);

        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (listView != null) {
            listView.adapter.update(false);
        }
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        adapter.whiteSectionStart();
        items.add(UItem.asCheck(ID_DISABLE_ADS, getString(R.string.DisableAds)).setChecked(JustgramConfig.disableAds));
        items.add(UItem.asCheck(ID_HIDE_ASK_QUESTION, getString(R.string.HideAskQuestion)).setChecked(JustgramConfig.hideAskQuestion));
        items.add(UItem.asCheck(ID_HIDE_TELEGRAM_FAQ, getString(R.string.HideTelegramFaq)).setChecked(JustgramConfig.hideTelegramFaq));
        items.add(UItem.asCheck(ID_HIDE_TELEGRAM_FEATURES, getString(R.string.HideTelegramFeatures)).setChecked(JustgramConfig.hideTelegramFeatures));
        items.add(UItem.asCheck(ID_HIDE_PRIVACY_POLICY, getString(R.string.HidePrivacyPolicy)).setChecked(JustgramConfig.hidePrivacyPolicy));
        items.add(UItem.asCheck(ID_HIDE_PREMIUM, getString(R.string.HidePremiumSettings)).setChecked(JustgramConfig.hidePremiumSettings));
        items.add(UItem.asCheck(ID_HIDE_STARS, getString(R.string.HideStarsSettings)).setChecked(JustgramConfig.hideStarsSettings));
        items.add(UItem.asCheck(ID_HIDE_GRAM, getString(R.string.HideGramSettings)).setChecked(JustgramConfig.hideGramSettings));
        items.add(UItem.asCheck(ID_HIDE_BUSINESS, getString(R.string.HideBusinessSettings)).setChecked(JustgramConfig.hideBusinessSettings));
        items.add(UItem.asCheck(ID_HIDE_GIFT, getString(R.string.HideGiftSettings)).setChecked(JustgramConfig.hideGiftSettings));
        items.add(UItem.asCheck(ID_HIDE_INPUT_GIFT, getString(R.string.HideInputGift)).setChecked(JustgramConfig.hideInputGift));
        items.add(UItem.asCheck(ID_HIDE_PREMIUM_REACTIONS, getString(R.string.HidePremiumReactions)).setChecked(JustgramConfig.hidePremiumReactions));
        items.add(UItem.asCheck(ID_HIDE_RECOMMENDED_STICKERS, getString(R.string.HideRecommendedStickers)).setChecked(JustgramConfig.hideRecommendedStickers));
        items.add(UItem.asCheck(ID_HIDE_RECOMMENDED_EMOJI, getString(R.string.HideRecommendedEmoji)).setChecked(JustgramConfig.hideRecommendedEmoji));
        items.add(UItem.asCheck(ID_HIDE_CHANNEL_GIFT, getString(R.string.HideChannelGift)).setChecked(JustgramConfig.hideChannelGift));
        items.add(UItem.asCheck(ID_HIDE_PROFILE_GIFT, getString(R.string.HideProfileGift)).setChecked(JustgramConfig.hideProfileGift));
        items.add(UItem.asCheck(ID_DISABLE_AI_EDIT, getString(R.string.DisableAiEdit)).setChecked(JustgramConfig.disableAiEdit));
        adapter.whiteSectionEnd();
    }

    private void setAdsDisabled(boolean disabled) {
        final boolean changed = JustgramConfig.disableAds != disabled;
        JustgramConfig.disableAds = disabled;
        if (changed) {
            JustgramConfig.saveConfig();
            clearAdsCache();
        }
    }

    private void clearAdsCache() {
        VideoAds.dropCache();
        if (JustgramConfig.disableAds) {
            // Drop sponsored messages that were already loaded, so they disappear right away.
            getMessagesController().clearSponsoredMessages();
        }
    }

    private void onClick(UItem item) {
        switch (item.id) {
            case ID_DISABLE_ADS:
                setAdsDisabled(!JustgramConfig.disableAds);
                break;
            case ID_HIDE_ASK_QUESTION:
                JustgramConfig.hideAskQuestion = !JustgramConfig.hideAskQuestion;
                JustgramConfig.saveConfig();
                break;
            case ID_HIDE_TELEGRAM_FAQ:
                JustgramConfig.hideTelegramFaq = !JustgramConfig.hideTelegramFaq;
                JustgramConfig.saveConfig();
                break;
            case ID_HIDE_TELEGRAM_FEATURES:
                JustgramConfig.hideTelegramFeatures = !JustgramConfig.hideTelegramFeatures;
                JustgramConfig.saveConfig();
                break;
            case ID_HIDE_PRIVACY_POLICY:
                JustgramConfig.hidePrivacyPolicy = !JustgramConfig.hidePrivacyPolicy;
                JustgramConfig.saveConfig();
                break;
            case ID_HIDE_PREMIUM:
                JustgramConfig.hidePremiumSettings = !JustgramConfig.hidePremiumSettings;
                JustgramConfig.saveConfig();
                break;
            case ID_HIDE_STARS:
                JustgramConfig.hideStarsSettings = !JustgramConfig.hideStarsSettings;
                JustgramConfig.saveConfig();
                break;
            case ID_HIDE_GRAM:
                JustgramConfig.hideGramSettings = !JustgramConfig.hideGramSettings;
                JustgramConfig.saveConfig();
                break;
            case ID_HIDE_BUSINESS:
                JustgramConfig.hideBusinessSettings = !JustgramConfig.hideBusinessSettings;
                JustgramConfig.saveConfig();
                break;
            case ID_HIDE_GIFT:
                JustgramConfig.hideGiftSettings = !JustgramConfig.hideGiftSettings;
                JustgramConfig.saveConfig();
                break;
            case ID_HIDE_INPUT_GIFT:
                JustgramConfig.hideInputGift = !JustgramConfig.hideInputGift;
                JustgramConfig.saveConfig();
                break;
            case ID_HIDE_PREMIUM_REACTIONS:
                JustgramConfig.hidePremiumReactions = !JustgramConfig.hidePremiumReactions;
                JustgramConfig.saveConfig();
                break;
            case ID_HIDE_RECOMMENDED_STICKERS:
                JustgramConfig.hideRecommendedStickers = !JustgramConfig.hideRecommendedStickers;
                JustgramConfig.saveConfig();
                break;
            case ID_HIDE_RECOMMENDED_EMOJI:
                JustgramConfig.hideRecommendedEmoji = !JustgramConfig.hideRecommendedEmoji;
                JustgramConfig.saveConfig();
                break;
            case ID_HIDE_CHANNEL_GIFT:
                JustgramConfig.hideChannelGift = !JustgramConfig.hideChannelGift;
                JustgramConfig.saveConfig();
                break;
            case ID_HIDE_PROFILE_GIFT:
                JustgramConfig.hideProfileGift = !JustgramConfig.hideProfileGift;
                JustgramConfig.saveConfig();
                break;
            case ID_DISABLE_AI_EDIT:
                JustgramConfig.disableAiEdit = !JustgramConfig.disableAiEdit;
                JustgramConfig.saveConfig();
                break;
        }
        listView.adapter.update(true);
    }
}
