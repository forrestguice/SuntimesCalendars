/**
    Copyright (C) 2020-2023 Forrest Guice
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

package com.forrestguice.suntimeswidget.calendar.task.calendars;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.net.Uri;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import android.util.Log;

import com.forrestguice.suntimescalendars.R;
import com.forrestguice.suntimeswidget.calendar.CalendarEventFlags;
import com.forrestguice.suntimeswidget.calendar.CalendarEventStrings;
import com.forrestguice.suntimeswidget.calendar.SuntimesCalendarAdapter;
import com.forrestguice.suntimeswidget.calendar.SuntimesCalendarSettings;
import com.forrestguice.suntimeswidget.calendar.TemplatePatternInterface;
import com.forrestguice.suntimeswidget.calendar.TemplatePatterns;
import com.forrestguice.suntimeswidget.calendar.task.CalendarGroups;
import com.forrestguice.suntimeswidget.calendar.task.SuntimesCalendar;
import com.forrestguice.suntimeswidget.calendar.task.SuntimesCalendarTaskInterface;
import com.forrestguice.suntimeswidget.calendar.task.SuntimesCalendarTaskProgress;
import com.forrestguice.suntimeswidget.calendar.CalendarEventTemplate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Acts as a ContentProvider -> SuntimesCalendar bridge; the constructor accepts a URI pointing to
 * a ContentProvider supporting creation of calendar entries.
 *
 * The referenced ContentProvider needs to support:
 * * SuntimesCalendar.QUERY_CALENDAR_INFO to retrieve calendar meta-data; row of [calendar_name(string), calendar_title(string), calendar_summary(string), calendar_color(int)]
 * * SuntimesCalendar.QUERY_CALENDAR_CONTENT to retrieve calendar entries; rows of [title(string), description(string), eventTimezone(string), dtstart(long), dtend(long), eventLocation(string), ...]
 *   ready to be passed to the SuntimesCalendarAdapter.createCalendarEntries method.
 */
@SuppressWarnings("Convert2Diamond")
public class ContentProviderCalendar extends SuntimesCalendarBase implements SuntimesCalendar
{
    public static final long DAY_MILLIS = 24 * 60 * 60 * 1000;
    public static final int CHUNK_DAYS = 7;
    public static final long CHUNK_MILLIS = CHUNK_DAYS * DAY_MILLIS;

    protected String calenderName = null;
    protected String contentUri = null;
    protected CalendarEventTemplate defaultTemplate = new CalendarEventTemplate(null, null, null);
    protected CalendarEventStrings defaultStrings = new CalendarEventStrings();
    protected CalendarEventFlags defaultFlags = new CalendarEventFlags();
    protected CalendarEventStrings defaultFlagLabels = new CalendarEventStrings();

    protected final List<String> templatePatterns = new ArrayList<>();
    protected final List<String> templatePatternHelp = new ArrayList<>();

    public ContentProviderCalendar(String uriString)
    {
        contentUri = uriString;
        if (!contentUri.endsWith("/")) {
            contentUri += "/";
        }
    }

    public String getContentUriString() {
        return contentUri;
    }

    @Override
    public String calendarName() {
        return calenderName;
    }

    @Override
    public CalendarEventTemplate defaultTemplate() {
        return defaultTemplate;
    }

    @Override
    public CalendarEventStrings defaultStrings() {
        return defaultStrings;
    }

    @Override
    public CalendarEventFlags defaultFlags() {
        return defaultFlags;
    }

    @Override
    public String flagLabel(int i)
    {
        if (i >= 0 && i < defaultFlagLabels.getCount()) {
            return defaultFlagLabels.getValue(i);
        } else return "";
    }

    @Override
    public void init(@NonNull Context context, @NonNull SuntimesCalendarSettings settings) throws SecurityException
    {
        super.init(context, settings);
        queryCalendarInfo();
        queryCalendarTemplateStrings();
        queryCalendarTemplateFlags();
        queryCalendarTemplatePatterns();
        calendarDesc = null;
        calendarColor = (calenderName != null ? settings.loadPrefCalendarColor(context, calendarName()) : calendarColor);
        defaultCalendarTitle = calendarTitle;
        calendarTitle = settings.loadPrefCalendarTitle(context, calendarName(), defaultCalendarTitle);
    }

    protected void queryCalendarInfo() throws SecurityException
    {
        Context context = contextRef.get();
        ContentResolver resolver = (context == null ? null : context.getContentResolver());
        if (resolver != null)
        {
            Uri uri = Uri.parse(contentUri + SuntimesCalendar.QUERY_CALENDAR_INFO);
            Cursor cursor = resolver.query(uri, SuntimesCalendar.QUERY_CALENDAR_INFO_PROJECTION, null, null, null);
            if (cursor != null)
            {
                cursor.moveToFirst();
                calenderName = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CALENDAR_NAME));
                calendarTitle = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CALENDAR_TITLE));
                calendarSummary = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CALENDAR_SUMMARY));
                calendarColor = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_CALENDAR_COLOR));

                int i_templateTitle = cursor.getColumnIndex(COLUMN_CALENDAR_TEMPLATE_TITLE);
                int i_templateDesc = cursor.getColumnIndex(COLUMN_CALENDAR_TEMPLATE_DESCRIPTION);
                int i_templateLocation = cursor.getColumnIndex(COLUMN_CALENDAR_TEMPLATE_LOCATION);
                if (i_templateTitle >= 0 && i_templateDesc >= 0 && i_templateLocation >= 0) {
                    defaultTemplate = new CalendarEventTemplate(cursor.getString(i_templateTitle), cursor.getString(i_templateDesc), cursor.getString(i_templateLocation));
                }
                cursor.close();
            }
        }
    }

    protected void queryCalendarTemplateStrings() throws SecurityException
    {
        Context context = contextRef.get();
        ContentResolver resolver = (context == null ? null : context.getContentResolver());
        if (resolver != null)
        {
            Uri uri = Uri.parse(contentUri + SuntimesCalendar.QUERY_CALENDAR_TEMPLATE_STRINGS);
            Cursor cursor = resolver.query(uri, SuntimesCalendar.QUERY_CALENDAR_TEMPLATE_STRINGS_PROJECTION, null, null, null);
            if (cursor != null)
            {
                ArrayList<String> values = new ArrayList<>();
                cursor.moveToFirst();
                while (!cursor.isAfterLast())
                {
                    int i_value = cursor.getColumnIndex(COLUMN_CALENDAR_TEMPLATE_STRINGS);
                    values.add(((i_value >= 0) ? cursor.getString(i_value) : null));
                    cursor.moveToNext();
                }
                cursor.close();
                defaultStrings = new CalendarEventStrings(values.toArray(new String[0]));
            }
        }
    }

    protected void queryCalendarTemplateFlags() throws SecurityException
    {
        Context context = contextRef.get();
        ContentResolver resolver = (context == null ? null : context.getContentResolver());
        if (resolver != null)
        {
            Uri uri = Uri.parse(contentUri + SuntimesCalendar.QUERY_CALENDAR_TEMPLATE_FLAGS);
            Cursor cursor = resolver.query(uri, SuntimesCalendar.QUERY_CALENDAR_TEMPLATE_FLAGS_PROJECTION, null, null, null);
            if (cursor != null)
            {
                ArrayList<String> flags = new ArrayList<>();
                ArrayList<String> labels = new ArrayList<>();
                cursor.moveToFirst();
                while (!cursor.isAfterLast())
                {
                    int i_flag = cursor.getColumnIndex(COLUMN_CALENDAR_TEMPLATE_FLAGS);
                    int i_label = cursor.getColumnIndex(COLUMN_CALENDAR_TEMPLATE_FLAG_LABELS);
                    flags.add(((i_flag >= 0) ? cursor.getString(i_flag) : null));
                    labels.add(((i_label >= 0) ? cursor.getString(i_label) : null));
                    cursor.moveToNext();
                }
                cursor.close();
                defaultFlags = new CalendarEventFlags(flags.toArray(new String[0]));
                defaultFlagLabels = new CalendarEventStrings(labels.toArray(new String[0]));
            }
        }
    }

    protected void queryCalendarTemplatePatterns() throws SecurityException
    {
        Context context = contextRef.get();
        ContentResolver resolver = (context == null ? null : context.getContentResolver());
        if (resolver != null)
        {
            Uri uri = Uri.parse(contentUri + SuntimesCalendar.QUERY_CALENDAR_TEMPLATE_PATTERNS);
            Cursor cursor = resolver.query(uri, SuntimesCalendar.QUERY_CALENDAR_TEMPLATE_PATTERNS_PROJECTION, null, null, null);
            if (cursor != null)
            {
                templatePatterns.clear();
                templatePatternHelp.clear();

                cursor.moveToFirst();
                while (!cursor.isAfterLast())
                {
                    int i_pattern = cursor.getColumnIndex(COLUMN_CALENDAR_TEMPLATE_PATTERNS);
                    int i_help = cursor.getColumnIndex(COLUMN_CALENDAR_TEMPLATE_PATTERN_HELP);

                    String pattern = ((i_pattern >= 0) ? cursor.getString(i_pattern) : null);
                    String help = ((i_help >= 0) ? cursor.getString(i_help) : null);
                    templatePatterns.add(pattern);
                    templatePatternHelp.add(help);

                    cursor.moveToNext();
                }
                cursor.close();
            }
        }
    }

    @Override
    public boolean initCalendar(@NonNull SuntimesCalendarSettings settings, @NonNull SuntimesCalendarAdapter adapter, @NonNull SuntimesCalendarTaskInterface task, @NonNull SuntimesCalendarTaskProgress progress0, @NonNull long[] window, @NonNull CalendarInitializer listener)
    {
        if (task.isCancelled()) {
            Log.w(getClass().getSimpleName(), "initCalendar :: task isCancelled");
            return false;
        }
        if (!listener.onStarted()) {
            Log.w(getClass().getSimpleName(), "initCalendar :: onStarted is false");
            return false;
        }

        long calendarID = listener.calendarID();
        if (calendarID != -1)
        {
            Context context = contextRef.get();
            ContentResolver resolver = (context == null ? null : context.getContentResolver());
            if (resolver != null)
            {
                String[] location = task.getLocation();
                new SuntimesCalendarSettings().saveCalendarNote(context, calendarName(), SuntimesCalendarSettings.NOTE_LOCATION_NAME, location[0]);

                Calendar startDate = Calendar.getInstance();
                startDate.setTimeInMillis(window[0]);

                Calendar endDate = Calendar.getInstance();
                endDate.setTimeInMillis(window[1]);

                int c = 0;
                String progressTitle = context.getString(R.string.summarylist_format, calendarTitle, location[0]);

                int totalProgress = (int)((window[1] - window[0]) / CHUNK_MILLIS);
                long start = window[0];
                for (long i = window[0]; i < window[1] && !task.isCancelled(); i += DAY_MILLIS)
                {
                    if (((i - start) > CHUNK_MILLIS) || ((i + DAY_MILLIS) > window[1]))
                    {
                        Cursor cursor = queryCursor(resolver, new long[] {start, i});
                        if (cursor == null) {
                            Log.w(getClass().getSimpleName(), "initCalendar :: null cursor!");
                            return false;
                        }

                        ArrayList<ContentValues> values = readCursor(calendarID, cursor, task);
                        listener.processEventValues( values.toArray(new ContentValues[0]) );
                        c++;
                        start = i;

                        SuntimesCalendarTaskProgress progress = task.createProgressObj(c, totalProgress, progressTitle);
                        progress.setProgress(c, totalProgress, progressTitle);
                        task.publishProgress(progress0, progress);
                    }
                }
                listener.onFinished();
                return true;

            } else {
                lastError = "Unable to getContentResolver! ";
                Log.e(getClass().getSimpleName(), lastError);
                return false;
            }
        } else {
            Log.w(getClass().getSimpleName(), "initCalendar :: calendarID is -1");
            return false;
        }
    }

    @Nullable
    private Cursor queryCursor(ContentResolver resolver, long[] window)
    {
        Uri uri = Uri.parse(contentUri + SuntimesCalendar.QUERY_CALENDAR_CONTENT + "/" + window[0] + "-" + window[1]);
        Cursor cursor;
        try {
            cursor = resolver.query(uri, null, null, null, null);
            if (cursor == null) {
                lastError = "Failed to resolve URI! " + uri;
                Log.e(getClass().getSimpleName(), lastError);
            }

        } catch (Exception e) {
            cursor = null;
            lastError = "Failed to query URI! " + uri + ": " + e;
            Log.e(getClass().getSimpleName(), lastError);
        }
        return cursor;
    }

    @NonNull
    private ArrayList<ContentValues> readCursor(long calendarID, @NonNull Cursor cursor, @NonNull SuntimesCalendarTaskInterface task)
    {
        cursor.moveToFirst();

        ArrayList<ContentValues> eventValues = new ArrayList<>();
        while (!cursor.isAfterLast() && !task.isCancelled())
        {
            ContentValues values = new ContentValues();
            DatabaseUtils.cursorRowToContentValues(cursor, values);

            boolean isValidEvent = (values.containsKey("title") && values.containsKey("description"));
            if (isValidEvent) {
                values.put("calendar_id", calendarID);
                eventValues.add(values);

            } else {
                Log.w(getClass().getSimpleName(), "Invalid event! result does not contain expected values; skipping..");
            }
            cursor.moveToNext();
        }
        cursor.close();
        return eventValues;
    }

    protected Map<String, String> defaultPatterns = null;

    @Override
    public TemplatePatternInterface[] supportedPatterns()
    {
        if (defaultPatterns == null)
        {
            defaultPatterns = new HashMap<>();
            Context context = contextRef.get();
            if (context != null) {
                for (TemplatePatternInterface pattern : TemplatePatterns.values()) {
                    if (pattern != null) {
                        defaultPatterns.put(pattern.getPattern(), pattern.getHelpText(context));    // collect default patterns (lazy init)
                    }
                }
            }
        }

        List<TemplatePatternInterface> patterns = new ArrayList<>();
        for (int i=0; i<templatePatterns.size(); i++)
        {
            String pattern = templatePatterns.get(i);
            String help = templatePatternHelp.get(i);
            if (help == null || help.trim().isEmpty()) {
                help = defaultPatterns.get(pattern);    // addons can include default patterns, override the help text, or leave it blank to show default help
            }
            patterns.add(createPattern(pattern, help));
        }
        return patterns.toArray(new TemplatePatternInterface[0]);
    }

    protected TemplatePatternInterface createPattern(String pattern, String help)
    {
        return new TemplatePatternInterface() {
            @Override
            public String getPattern() {
                return pattern;
            }

            @Override
            public String getHelpText(Context context) {
                return help;
            }
        };
    }

    @Override
    public String[] getGroups() {
        return new String[] { CalendarGroups.GROUP_ADDON };
    }

    @Override
    public int priority() {
        return 0;
    }

}
