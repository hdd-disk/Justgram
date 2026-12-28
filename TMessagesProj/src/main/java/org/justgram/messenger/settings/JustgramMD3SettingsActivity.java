package org.justgram.messenger.settings;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

import com.exteragram.messenger.utils.ui.PopupUtils;

import org.justgram.messenger.JustgramConfig;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

public class JustgramMD3SettingsActivity extends BaseFragment {
    private UniversalRecyclerView listView;

    private final static int ID_MD3_SWITCHES = 1;
    private final static int ID_MD3_SLIDERS = 2;
    private final static int ID_MD3_FABS = 3;
    private final static int ID_MD3_SECTIONS = 4;
    private final static int ID_MD3_AVATARS = 5;
    private final static int ID_MD3_BOTTOM_TABS = 6;
    private final static int ID_MD3_PROFILE_ACTIONS = 7;
    private final static int ID_MD3_NAVIGATION_ANIMATION = 8;
    private final static int ID_PREDICTIVE_BACK_MODE = 9;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(getString(R.string.MD3Settings));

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
        items.add(UItem.asCheck(ID_MD3_SWITCHES, getString(R.string.MD3Switches)).setChecked(JustgramConfig.material3Switches));
        items.add(UItem.asCheck(ID_MD3_SLIDERS, getString(R.string.MD3Sliders)).setChecked(JustgramConfig.material3Sliders));
        items.add(UItem.asCheck(ID_MD3_FABS, getString(R.string.MD3Fabs)).setChecked(JustgramConfig.material3Fabs));
        items.add(UItem.asCheck(ID_MD3_SECTIONS, getString(R.string.MD3Sections)).setChecked(JustgramConfig.m3SectionsStyle));
        items.add(UItem.asCheck(ID_MD3_AVATARS, getString(R.string.MD3Avatars)).setChecked(JustgramConfig.material3Avatars));
        items.add(UItem.asCheck(ID_MD3_BOTTOM_TABS, getString(R.string.MD3BottomTabs)).setChecked(JustgramConfig.m3BottomTabs));
        items.add(UItem.asCheck(ID_MD3_PROFILE_ACTIONS, getString(R.string.MD3ProfileActions)).setChecked(JustgramConfig.materialProfileActions));
        items.add(UItem.asCheck(ID_MD3_NAVIGATION_ANIMATION, getString(R.string.MD3NavigationAnimation)).setChecked(JustgramConfig.m3NavigationAnimation));
        items.add(UItem.asSettingsCell(ID_PREDICTIVE_BACK_MODE, getString(R.string.PredictiveBack), getPredictiveBackModeValue()));
        adapter.whiteSectionEnd();
    }

    private void onClick(UItem item, View view) {
        switch (item.id) {
            case ID_MD3_SWITCHES:
                JustgramConfig.material3Switches = !JustgramConfig.material3Switches;
                applyMd3Change();
                break;
            case ID_MD3_SLIDERS:
                JustgramConfig.material3Sliders = !JustgramConfig.material3Sliders;
                applyMd3Change();
                break;
            case ID_MD3_FABS:
                JustgramConfig.material3Fabs = !JustgramConfig.material3Fabs;
                applyMd3Change();
                break;
            case ID_MD3_SECTIONS:
                JustgramConfig.m3SectionsStyle = !JustgramConfig.m3SectionsStyle;
                applyMd3Change();
                break;
            case ID_MD3_AVATARS:
                JustgramConfig.material3Avatars = !JustgramConfig.material3Avatars;
                applyMd3Change();
                break;
            case ID_MD3_BOTTOM_TABS:
                JustgramConfig.m3BottomTabs = !JustgramConfig.m3BottomTabs;
                applyMd3Change();
                break;
            case ID_MD3_PROFILE_ACTIONS:
                JustgramConfig.materialProfileActions = !JustgramConfig.materialProfileActions;
                applyMd3Change();
                break;
            case ID_MD3_NAVIGATION_ANIMATION:
                JustgramConfig.m3NavigationAnimation = !JustgramConfig.m3NavigationAnimation;
                applyMd3Change();
                break;
            case ID_PREDICTIVE_BACK_MODE:
                showPredictiveBackModeDialog();
                break;
        }
    }

    private void applyMd3Change() {
        JustgramConfig.saveConfig();
        listView.adapter.update(true);
        if (parentLayout != null) {
            parentLayout.rebuildAllFragmentViews(true, true);
        }
    }

    private CharSequence getPredictiveBackModeValue() {
        switch (JustgramConfig.predictiveBackMode) {
            case JustgramConfig.PREDICTIVE_BACK_OFF:
                return getString(R.string.PredictiveBackOff);
            case JustgramConfig.PREDICTIVE_BACK_STOCK:
                return getString(R.string.PredictiveBackStock);
            default:
                return getString(R.string.PredictiveBackMaterial3);
        }
    }

    private void showPredictiveBackModeDialog() {
        if (getParentActivity() == null) {
            return;
        }
        CharSequence[] items = new CharSequence[]{
                getString(R.string.PredictiveBackOff),
                getString(R.string.PredictiveBackStock),
                getString(R.string.PredictiveBackMaterial3)
        };
        PopupUtils.showDialog(items, getString(R.string.PredictiveBack), JustgramConfig.predictiveBackMode, getContext(), index -> {
            JustgramConfig.predictiveBackMode = index;
            JustgramConfig.saveConfig();
            if (listView != null) {
                listView.adapter.update(true);
            }
        });
    }
}
