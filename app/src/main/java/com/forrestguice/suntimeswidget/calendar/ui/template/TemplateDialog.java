/*
    Copyright (C) 2023 Forrest Guice
    This file is part of SuntimesCalendars.

    SuntimesCalendars is free software: you can redistribute it and/or modify
    it under the terms of the GNU General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    (at your option) any later version.

    SuntimesCalendars is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with SuntimesCalendars.  If not, see <http://www.gnu.org/licenses/>.
*/
package com.forrestguice.suntimeswidget.calendar.ui.template;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.forrestguice.suntimeswidget.calendar.CalendarEventStrings;
import com.forrestguice.suntimeswidget.calendar.TemplatePatternInterface;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.forrestguice.suntimeswidget.views.BottomSheetDialogFragmentBase;

import com.forrestguice.suntimeswidget.calendar.SuntimesCalendarSettingsFactory;
import com.forrestguice.suntimeswidget.views.TooltipCompat;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.TextView;

import com.forrestguice.suntimescalendars.R;
import com.forrestguice.suntimeswidget.calendar.SuntimesCalendarDescriptor;
import com.forrestguice.suntimeswidget.calendar.SuntimesCalendarFactory;
import com.forrestguice.suntimeswidget.calendar.CalendarEventTemplate;
import com.forrestguice.suntimeswidget.calendar.SuntimesCalendarSettings;
import com.forrestguice.suntimeswidget.calendar.TemplatePatterns;
import com.forrestguice.suntimeswidget.calendar.task.SuntimesCalendar;
import com.forrestguice.suntimeswidget.calendar.ui.HelpDialog;
import com.forrestguice.suntimeswidget.views.Toast;
import com.forrestguice.suntimeswidget.views.ViewUtils;

import androidx.fragment.app.FragmentManager;

public class TemplateDialog extends BottomSheetDialogFragmentBase
{
    public static final String DIALOGTAG_PREVIEW = "TemplateDialog_Preview";
    public static final String DIALOGTAG_STRINGS = "TemplateDialog_Strings";
    public static final String DIALOGTAG_HELP = "TemplateDialog_Help";

    protected TextView text_dialog_title;
    protected EditText edit_title, edit_desc, edit_location;

    public TemplateDialog() {
        initArgs();
        setModified(false);
    }

    /**
     * setCalendar
     */
    public void setCalendar(String calendar) {
        getArgs().putString(KEY_CALENDAR, calendar);
    }
    public String getCalendar() {
        return getArgs().getString(KEY_CALENDAR);
    }
    public static final String KEY_CALENDAR = "calendar";

    /**
     * isModified
     */
    public boolean isModified() {
        return getArgs().getBoolean(KEY_MODIFIED, false);
    }
    public void setModified(boolean value) {
        getArgs().putBoolean(KEY_MODIFIED, value);
    }
    public static final String KEY_MODIFIED = "ismodified";

    /**
     * setTemplate
     */
    public void setTemplate(@Nullable CalendarEventTemplate template) {
        data = template;
        getArgs().putParcelable(KEY_DATA, template);
    }
    @Nullable
    public CalendarEventTemplate getTemplate() {
        if (data == null) {
            data = getArgs().getParcelable(KEY_DATA);
        }
        return data;
    }
    protected CalendarEventTemplate data = null;
    public static final String KEY_DATA = "data";

    /**
     * setSupportedPatterns
     */
    public void setSupportedPatterns(TemplatePatternInterface... patterns) {
        supportedPatterns = patterns;
    }
    protected TemplatePatternInterface[] supportedPatterns = TemplatePatterns.values();

    /**
     * getResult
     */
    public CalendarEventTemplate getResult() {
        return new CalendarEventTemplate(edit_title.getText().toString(), edit_desc.getText().toString(), edit_location.getText().toString());
    }

    /**
     * setTheme
     */
    public void setThemeOverride(int themeResID) {
        getArgs().putInt(KEY_DIALOGTHEME, themeResID);
    }
    public int getThemeOverride() {
        return getArgs().getInt(KEY_DIALOGTHEME, R.style.AppTheme_Dark);
    }
    public static final String KEY_DIALOGTHEME = "themeResID";

    @Override
    @NonNull
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        return new BottomSheetDialog(requireContext(), getTheme());
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle savedState)
    {
        //int themeResID = getTheme();
        //@SuppressLint("RestrictedApi") ContextThemeWrapper contextWrapper = new ContextThemeWrapper(getActivity(), themeResID);    // hack: contextWrapper required because base theme is not properly applied
        View dialogContent = inflater.cloneInContext(getActivity()).inflate(R.layout.layout_dialog_template, parent, true);  // TODO
        initViews(getActivity(), dialogContent);

        //if (savedState != null) {
        //}
        return dialogContent;
    }

    protected void initViews(Context context, View dialogContent)
    {
        text_dialog_title = (TextView) dialogContent.findViewById(R.id.text_title);
        edit_title = (EditText) dialogContent.findViewById(R.id.edit_title);
        edit_desc = (EditText) dialogContent.findViewById(R.id.edit_desc);
        edit_location = (EditText) dialogContent.findViewById(R.id.edit_location);
        setTextWatchers();

        Button strings_button = (Button) dialogContent.findViewById(R.id.strings_button);
        if (strings_button != null) {
            TooltipCompat.setTooltipText(strings_button, strings_button.getContentDescription());
            strings_button.setOnClickListener(onStringsButtonClicked);
        }

        ImageButton accept_button = (ImageButton) dialogContent.findViewById(R.id.accept_button);
        if (accept_button != null) {
            TooltipCompat.setTooltipText(accept_button, accept_button.getContentDescription());
            accept_button.setOnClickListener(onAcceptButtonClicked);
        }

        ImageButton cancel_button = (ImageButton) dialogContent.findViewById(R.id.back_button);
        if (cancel_button != null) {
            TooltipCompat.setTooltipText(cancel_button, cancel_button.getContentDescription());
            cancel_button.setOnClickListener(onCancelButtonClicked);
        }

        ImageButton help_button = (ImageButton) dialogContent.findViewById(R.id.help_button);
        if (help_button != null) {
            TooltipCompat.setTooltipText(help_button, help_button.getContentDescription());
            help_button.setOnClickListener(onHelpButtonClicked);
        }
    }

    private final TextWatcher edit_title_listener = new TextWatcher() {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {}
        @Override
        public void afterTextChanged(Editable s)
        {
            CalendarEventTemplate data = getTemplate();
            if (data != null) {
                data.setTitle(s.toString());
                setTemplate(data);
            }
            setModified(true);
        }
    };
    private final TextWatcher edit_desc_listener = new TextWatcher() {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {}
        @Override
        public void afterTextChanged(Editable s)
        {
            CalendarEventTemplate data = getTemplate();
            if (data != null) {
                data.setDesc(s.toString());
                setTemplate(data);
            }
            setModified(true);
        }
    };
    private final TextWatcher edit_location_listener = new TextWatcher() {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {}
        @Override
        public void afterTextChanged(Editable s)
        {
            CalendarEventTemplate data = getTemplate();
            if (data != null)
            {
                String value = s.toString();
                data.setLocation(value.isEmpty() ? null : value);
                setTemplate(data);
            }
            setModified(true);
        }
    };

    protected void setTextWatchers()
    {
        edit_title.addTextChangedListener(edit_title_listener);
        edit_desc.addTextChangedListener(edit_desc_listener);
        edit_location.addTextChangedListener(edit_location_listener);
    }
    protected void clearTextWatchers()
    {
        edit_title.removeTextChangedListener(edit_title_listener);
        edit_desc.removeTextChangedListener(edit_desc_listener);
        edit_location.removeTextChangedListener(edit_location_listener);
    }

    protected void updateViews(Context context)
    {
        String calendar = getCalendar();
        if (calendar != null)
        {
            SuntimesCalendarDescriptor descriptor = SuntimesCalendarDescriptor.getDescriptor(context, calendar);
            if (text_dialog_title != null) {
                text_dialog_title.setText(descriptor != null ? descriptor.calendarTitle() : calendar);
            }

            clearTextWatchers();
            CalendarEventTemplate data = getTemplate();
            if (data != null)
            {
                edit_title.setText(data.getTitle());
                edit_desc.setText(data.getDesc());
                edit_location.setText(data.getLocation());

            } else {
                edit_title.setText("");
                edit_desc.setText("");
                edit_location.setText("");
            }
            setTextWatchers();

        } else {
            if (text_dialog_title != null) {
                text_dialog_title.setText("");
            }
        }
    }

    @Override
    public void onResume()
    {
        super.onResume();

        FragmentManager fragments = getChildFragmentManager();
        HelpDialog helpDialog = (HelpDialog) fragments.findFragmentByTag(DIALOGTAG_HELP);
        if (helpDialog != null) {
            helpDialog.setDialogListener(helpDialogListener);
        }

        TemplatePreviewDialog previewDialog = (TemplatePreviewDialog) fragments.findFragmentByTag(DIALOGTAG_PREVIEW);
        if (previewDialog != null) {
            previewDialog.setSettings(getSettings());
        }

        EventStringsDialog stringsDialog = (EventStringsDialog) fragments.findFragmentByTag(DIALOGTAG_STRINGS);
        if (stringsDialog != null) {
            stringsDialog.setSettings(getSettings());
            stringsDialog.setDialogListener(stringsDialogListener);
        }

        updateViews(getActivity());
        expandSheet(getDialog());
    }

    private static void expandSheet(DialogInterface dialog)
    {
        if (dialog != null) {
            BottomSheetDialog bottomSheet = (BottomSheetDialog) dialog;
            FrameLayout layout = (FrameLayout) bottomSheet.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (layout != null) {
                BottomSheetBehavior<?> behavior = BottomSheetBehavior.from(layout);
                behavior.setHideable(false);
                behavior.setSkipCollapsed(false);
                ViewUtils.disableTouchOutsideBehavior(bottomSheet);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            }
        }
    }

    protected View.OnClickListener onAcceptButtonClicked = new ViewUtils.ThrottledClickListener(new View.OnClickListener() {
        @Override
        public void onClick(View v)
        {
            if (dialogListener != null) {
                dialogListener.onDialogAccepted(TemplateDialog.this);
            }
            Dialog dialog = getDialog();
            if (dialog != null) {
                dialog.dismiss();
            }
        }
    });

    protected View.OnClickListener onCancelButtonClicked = new ViewUtils.ThrottledClickListener(new View.OnClickListener() {
        @Override
        public void onClick(View v)
        {
            if (dialogListener != null) {
                dialogListener.onDialogCanceled(TemplateDialog.this);
            }
            Dialog dialog = getDialog();
            if (dialog != null) {
                dialog.dismiss();
            }
        }
    });

    private final View.OnClickListener onHelpButtonClicked = new ViewUtils.ThrottledClickListener(new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            showHelp();
        }
    });

    protected void showHelp()
    {
        HelpDialog helpDialog = new HelpDialog();
        helpDialog.setShowDefaultsButton(true);
        helpDialog.setContent(getString(R.string.help_template, TemplatePatterns.getPatternHelpText(getActivity(), supportedPatterns)) + "<br/>");
        helpDialog.setDialogListener(helpDialogListener);
        helpDialog.show(getChildFragmentManager(), DIALOGTAG_HELP);
    }

    private final HelpDialog.DialogListener helpDialogListener = new HelpDialog.DialogListener()
    {
        @Override
        public void onRestoreDefaultsClicked(HelpDialog dialog)
        {
            Context context = getActivity();
            SuntimesCalendar calendarObj = new SuntimesCalendarFactory().createCalendar(context, SuntimesCalendarDescriptor.getDescriptor(context, getCalendar()), getSettings());
            SuntimesCalendarSettings.clearPrefCalendarTemplate(context, getCalendar());
            setTemplate(calendarObj != null ? calendarObj.defaultTemplate() : null);
            setModified(true);

            dialog.dismiss();
            updateViews(context);
            Toast.makeText(getActivity(), getString(R.string.template_dialog_defaults_toast), Toast.LENGTH_SHORT).show();

            int animDelay = getResources().getInteger(android.R.integer.config_longAnimTime);
            text_dialog_title.postDelayed(new Runnable() {
                @Override
                public void run() {
                    dismiss();
                }
            }, animDelay);
        }
    };

    protected View.OnClickListener onStringsButtonClicked = new ViewUtils.ThrottledClickListener(new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            showStringsDialog();
        }
    });

    protected void showStringsDialog()
    {
        Context context = getActivity();
        String calendar = getCalendar();
        SuntimesCalendar calendarObj = new SuntimesCalendarFactory().createCalendar(context, SuntimesCalendarDescriptor.getDescriptor(context, calendar), getSettings());
        CalendarEventStrings defaultStrings = (calendarObj != null ? calendarObj.defaultStrings() : null);

        EventStringsDialog dialog = new EventStringsDialog();
        dialog.setCalendar(getCalendar());
        dialog.setSettings(getSettings());
        dialog.setData(SuntimesCalendarSettings.loadPrefCalendarStrings(context, calendar, defaultStrings));
        dialog.setDialogListener(stringsDialogListener);
        dialog.show(getChildFragmentManager(), DIALOGTAG_STRINGS);
    }

    private final EventStringsDialog.DialogListener stringsDialogListener = new EventStringsDialog.DialogListener()
    {
        @Override
        public void onDialogAccepted(EventStringsDialog dialog)
        {
            Context context = getActivity();
            if (context != null) {
                SuntimesCalendarSettings.savePrefCalendarStrings(context, getCalendar(), dialog.getResult());
                Toast.makeText(context, context.getString(R.string.templatestrings_dialog_saved_toast), Toast.LENGTH_SHORT).show();
            }
        }
    };

    protected View.OnClickListener onPreviewButtonClicked = new ViewUtils.ThrottledClickListener(new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            showPreviewDialog();
        }
    });
    protected void showPreviewDialog()
    {
        TemplatePreviewDialog dialog = new TemplatePreviewDialog();
        dialog.setSettings(getSettings());
        dialog.setCalendar(getCalendar());
        dialog.setTemplate(getTemplate());
        dialog.show(getChildFragmentManager(), DIALOGTAG_PREVIEW);
    }

    /**
     * getSettings
     */
    public SuntimesCalendarSettings getSettings() {
        return ((settings != null) ? settings : SuntimesCalendarSettingsFactory.createSettings());
    }
    public void setSettings(SuntimesCalendarSettings settings) {
        this.settings = settings;
    }
    protected SuntimesCalendarSettings settings = null;

    @Override
    public void onSaveInstanceState( @NonNull Bundle out ) {
        super.onSaveInstanceState(out);
    }

    @Override
    public void onDismiss( @NonNull DialogInterface dialog ) {
        super.onDismiss(dialog);
    }

    /**
     * DialogListener
     */
    public static abstract class DialogListener
    {
        public void onDialogAccepted(TemplateDialog dialog) {}
        public void onDialogCanceled(TemplateDialog dialog) {}
    }
    public DialogListener dialogListener = null;
    public void setDialogListener( DialogListener listener )
    {
        this.dialogListener = listener;
    }

}
