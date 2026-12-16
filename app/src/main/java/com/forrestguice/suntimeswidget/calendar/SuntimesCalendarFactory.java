/**
    Copyright (C) 2020 Forrest Guice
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

package com.forrestguice.suntimeswidget.calendar;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import android.util.Log;

import com.forrestguice.suntimeswidget.calendar.task.SuntimesCalendar;
import com.forrestguice.suntimeswidget.calendar.task.calendars.ContentProviderCalendar;

import java.lang.reflect.InvocationTargetException;

public class SuntimesCalendarFactory
{
    @Nullable
    public SuntimesCalendar createCalendar(Context context, SuntimesCalendarDescriptor descriptor, @NonNull SuntimesCalendarSettings settings) {
        return (descriptor != null ? createCalendar(context, descriptor.calendarRef(), settings) : null);
    }

    @Nullable
    public SuntimesCalendar createCalendar(Context context, String classRef, @NonNull SuntimesCalendarSettings settings)
    {
        SuntimesCalendar calendar = null;
        if (classRef != null)
        {
            if (classRef.startsWith("content:"))
            {
                calendar = new ContentProviderCalendar(classRef);
                calendar.init(context, settings);
                if (calendar.calendarName() == null) {
                    Log.e(getClass().getSimpleName(), "Failed to createCalendar! No such content provider: " + classRef);
                    calendar = null;
                }

            } else {
                Class<?> calendarClass;
                try {
                    calendarClass = Class.forName(classRef);
                    calendar = (SuntimesCalendar) calendarClass.getDeclaredConstructor().newInstance();
                    calendar.init(context, settings);

                } catch (InvocationTargetException e) {
                    Log.e(getClass().getSimpleName(), "Failed to createCalendar! " + e);
                } catch (NoSuchMethodException e) {
                    Log.e(getClass().getSimpleName(), "Failed to createCalendar! " + e);
                } catch (ClassNotFoundException e) {
                    Log.e(getClass().getSimpleName(), "Failed to createCalendar! " + e);
                } catch (IllegalAccessException e) {
                    Log.e(getClass().getSimpleName(), "Failed to createCalendar! " + e);
                } catch (InstantiationException e) {
                    Log.e(getClass().getSimpleName(), "Failed to createCalendar! " + e);
                }
            }
        }
        return calendar;
    }
}
