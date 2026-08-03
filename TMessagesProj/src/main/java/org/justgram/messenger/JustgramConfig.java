package org.justgram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import org.telegram.messenger.ApplicationLoader;

public class JustgramConfig {

    private static final Object sync = new Object();
    private static boolean loaded = false;

    public static boolean disableAds = true;
    public static boolean showAccountId = true;
    public static boolean fingerprintProtection = true;
    public static boolean webSocketTransport = false;
    public static String webSocketDomain = "";
    public static boolean hideTabsSubtitles = false;
    public static float liquidGlassOpacity = 0.85f;
    public static boolean sectionsSeparatedHeaders = true;
    public static boolean adaptiveChatTitle = true;
    public static boolean hideCallButton = false;
    public static boolean disableNumberRounding = false;
    public static boolean showSecondsInMessageTime = false;
    public static boolean confirmLinks = true;
    public static int chatListTitleMode = 0;
    public static String chatListTitleCustom = "";

    public static boolean material3Switches = false;
    public static boolean material3Sliders = false;
    public static boolean material3Fabs = true;
    public static boolean m3SectionsStyle = false;
    public static boolean material3Avatars = false;
    public static boolean materialProfileActions = false;
    public static boolean m3NavigationAnimation = false;
    public static boolean m3BottomTabs = false;
    public static final int PREDICTIVE_BACK_OFF = 0;
    public static final int PREDICTIVE_BACK_STOCK = 1;
    public static final int PREDICTIVE_BACK_MATERIAL3 = 2;
    public static int predictiveBackMode = PREDICTIVE_BACK_MATERIAL3;

    public static boolean hideAskQuestion = true;
    public static boolean hideTelegramFaq = true;
    public static boolean hideTelegramFeatures = true;
    public static boolean hidePrivacyPolicy = true;
    public static boolean hidePremiumSettings = true;
    public static boolean hideStarsSettings = true;
    public static boolean hideGramSettings = true;
    public static boolean hideBusinessSettings = true;
    public static boolean hideGiftSettings = true;
    public static boolean hideInputGift = true;
    public static boolean hidePremiumReactions = true;
    public static boolean hideRecommendedStickers = true;
    public static boolean hideRecommendedEmoji = true;
    public static boolean hideChannelGift = true;
    public static boolean hideProfileGift = true;
    public static boolean disableAiEdit = true;

    public static boolean altSoundIn = false;

    public static boolean xrayRandomPort = false;
    public static int xrayLocalPort = 25565;
    public static String xrayProfilesJson = "[]";
    public static String xraySubscriptionsJson = "[]";
    public static String xrayActiveProfileId = null;

    public static boolean useChatAttachMediaMenu = false;
    public static boolean iOSMessageInputField = false;

    static {
        loadConfig();
    }

    public static void loadConfig() {
        synchronized (sync) {
            if (loaded) {
                return;
            }
            Context context = ApplicationLoader.applicationContext;
            if (context == null) {
                return;
            }
            SharedPreferences preferences = getSettings();
            disableAds = preferences.getBoolean("disableAds", true);
            showAccountId = preferences.getBoolean("showAccountId", true);
            fingerprintProtection = preferences.getBoolean("fingerprintProtection", true);
            webSocketTransport = preferences.getBoolean("webSocketTransport", false);
            webSocketDomain = preferences.getString("webSocketDomain", "");
            hideTabsSubtitles = preferences.getBoolean("hideTabsSubtitles", false);
            liquidGlassOpacity = preferences.getFloat("liquidGlassOpacity", 0.85f);
            sectionsSeparatedHeaders = preferences.getBoolean("sectionsSeparatedHeaders", true);
            adaptiveChatTitle = preferences.getBoolean("adaptiveChatTitle", true);
            hideCallButton = preferences.getBoolean("hideCallButton", false);
            disableNumberRounding = preferences.getBoolean("disableNumberRounding", false);
            showSecondsInMessageTime = preferences.getBoolean("showSecondsInMessageTime", false);
            confirmLinks = preferences.getBoolean("confirmLinks", true);
            chatListTitleMode = preferences.getInt("chatListTitleMode", 0);
            chatListTitleCustom = preferences.getString("chatListTitleCustom", "");
            material3Switches = preferences.getBoolean("material3Switches", false);
            material3Sliders = preferences.getBoolean("material3Sliders", false);
            material3Fabs = preferences.getBoolean("material3Fabs", true);
            m3SectionsStyle = preferences.getBoolean("m3SectionsStyle", false);
            material3Avatars = preferences.getBoolean("material3Avatars", false);
            materialProfileActions = preferences.getBoolean("materialProfileActions", false);
            m3NavigationAnimation = preferences.getBoolean("m3NavigationAnimation", false);
            m3BottomTabs = preferences.getBoolean("m3BottomTabs", false);
            predictiveBackMode = preferences.getInt("predictiveBackMode", PREDICTIVE_BACK_MATERIAL3);
            final boolean irritantsInitialized = preferences.getBoolean("irritantsInitialized", false);
            if (irritantsInitialized) {
                hideAskQuestion = preferences.getBoolean("hideAskQuestion", true);
                hideTelegramFaq = preferences.getBoolean("hideTelegramFaq", true);
                hideTelegramFeatures = preferences.getBoolean("hideTelegramFeatures", true);
                hidePrivacyPolicy = preferences.getBoolean("hidePrivacyPolicy", true);
                hidePremiumSettings = preferences.getBoolean("hidePremiumSettings", true);
                hideStarsSettings = preferences.getBoolean("hideStarsSettings", true);
                hideGramSettings = preferences.getBoolean("hideGramSettings", true);
                hideBusinessSettings = preferences.getBoolean("hideBusinessSettings", true);
                hideGiftSettings = preferences.getBoolean("hideGiftSettings", true);
            } else {
                hideAskQuestion = hideTelegramFaq = hideTelegramFeatures = hidePrivacyPolicy = true;
                hidePremiumSettings = hideStarsSettings = hideGramSettings = hideBusinessSettings = hideGiftSettings = true;
            }
            hideInputGift = preferences.getBoolean("hideInputGift", true);
            hidePremiumReactions = preferences.getBoolean("hidePremiumReactions", true);
            hideRecommendedStickers = preferences.getBoolean("hideRecommendedStickers", true);
            hideRecommendedEmoji = preferences.getBoolean("hideRecommendedEmoji", true);
            hideChannelGift = preferences.getBoolean("hideChannelGift", true);
            hideProfileGift = preferences.getBoolean("hideProfileGift", true);
            disableAiEdit = preferences.getBoolean("disableAiEdit", true);
            altSoundIn = preferences.getBoolean("altSoundIn", false);
            useChatAttachMediaMenu = preferences.getBoolean("useChatAttachMediaMenu", false);
            iOSMessageInputField = preferences.getBoolean("iOSMessageInputField", false);

            xrayRandomPort = preferences.getBoolean("xrayRandomPort", false);
            xrayLocalPort = preferences.getInt("xrayLocalPort", 25565);
            xrayProfilesJson = preferences.getString("xrayProfilesJson", "[]");
            xraySubscriptionsJson = preferences.getString("xraySubscriptionsJson", "[]");
            xrayActiveProfileId = preferences.getString("xrayActiveProfileId", null);

            loaded = true;
        }
    }

    public static void saveConfig() {
        synchronized (sync) {
            SharedPreferences preferences = getSettings();
            SharedPreferences.Editor editor = preferences.edit();
            editor.putBoolean("disableAds", disableAds);
            editor.putBoolean("showAccountId", showAccountId);
            editor.putBoolean("fingerprintProtection", fingerprintProtection);
            editor.putBoolean("webSocketTransport", webSocketTransport);
            editor.putString("webSocketDomain", webSocketDomain);
            editor.putBoolean("hideTabsSubtitles", hideTabsSubtitles);
            editor.putFloat("liquidGlassOpacity", liquidGlassOpacity);
            editor.putBoolean("sectionsSeparatedHeaders", sectionsSeparatedHeaders);
            editor.putBoolean("adaptiveChatTitle", adaptiveChatTitle);
            editor.putBoolean("hideCallButton", hideCallButton);
            editor.putBoolean("disableNumberRounding", disableNumberRounding);
            editor.putBoolean("showSecondsInMessageTime", showSecondsInMessageTime);
            editor.putBoolean("confirmLinks", confirmLinks);
            editor.putInt("chatListTitleMode", chatListTitleMode);
            editor.putString("chatListTitleCustom", chatListTitleCustom);
            editor.putBoolean("material3Switches", material3Switches);
            editor.putBoolean("material3Sliders", material3Sliders);
            editor.putBoolean("material3Fabs", material3Fabs);
            editor.putBoolean("m3SectionsStyle", m3SectionsStyle);
            editor.putBoolean("material3Avatars", material3Avatars);
            editor.putBoolean("materialProfileActions", materialProfileActions);
            editor.putBoolean("m3NavigationAnimation", m3NavigationAnimation);
            editor.putBoolean("m3BottomTabs", m3BottomTabs);
            editor.putInt("predictiveBackMode", predictiveBackMode);
            editor.putBoolean("irritantsInitialized", true);
            editor.putBoolean("hideAskQuestion", hideAskQuestion);
            editor.putBoolean("hideTelegramFaq", hideTelegramFaq);
            editor.putBoolean("hideTelegramFeatures", hideTelegramFeatures);
            editor.putBoolean("hidePrivacyPolicy", hidePrivacyPolicy);
            editor.putBoolean("hidePremiumSettings", hidePremiumSettings);
            editor.putBoolean("hideStarsSettings", hideStarsSettings);
            editor.putBoolean("hideGramSettings", hideGramSettings);
            editor.putBoolean("hideBusinessSettings", hideBusinessSettings);
            editor.putBoolean("hideGiftSettings", hideGiftSettings);
            editor.putBoolean("hideInputGift", hideInputGift);
            editor.putBoolean("hidePremiumReactions", hidePremiumReactions);
            editor.putBoolean("hideRecommendedStickers", hideRecommendedStickers);
            editor.putBoolean("hideRecommendedEmoji", hideRecommendedEmoji);
            editor.putBoolean("hideChannelGift", hideChannelGift);
            editor.putBoolean("hideProfileGift", hideProfileGift);
            editor.putBoolean("disableAiEdit", disableAiEdit);
            editor.putBoolean("altSoundIn", altSoundIn);
            editor.putBoolean("useChatAttachMediaMenu", useChatAttachMediaMenu);
            editor.putBoolean("iOSMessageInputField", iOSMessageInputField);

            editor.putBoolean("xrayRandomPort", xrayRandomPort);
            editor.putInt("xrayLocalPort", xrayLocalPort);
            editor.putString("xrayProfilesJson", xrayProfilesJson);
            editor.putString("xraySubscriptionsJson", xraySubscriptionsJson);
            editor.putString("xrayActiveProfileId", xrayActiveProfileId);

            editor.apply();
        }
    }

    public static SharedPreferences getSettings() {
        return ApplicationLoader.applicationContext.getSharedPreferences("JustgramConfig", Context.MODE_PRIVATE);
    }

    public static void toggleFingerprintProtection() {
        fingerprintProtection = !fingerprintProtection;
        saveConfig();
    }
}
