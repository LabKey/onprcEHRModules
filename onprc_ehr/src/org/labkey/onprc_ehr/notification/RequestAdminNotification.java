/*
 * Copyright (c) 2014-2026 LabKey Corporation
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.labkey.onprc_ehr.notification;

import org.labkey.api.data.Container;
import org.labkey.api.module.Module;
import org.labkey.api.security.User;
import org.labkey.api.ehr.notification.AbstractEHRNotification;
import org.labkey.api.util.HtmlString;
import org.labkey.api.util.HtmlStringBuilder;

import java.util.Date;

/**
 * User: bbimber
 * Date: 8/4/12
 * Time: 4:30 PM
 */
public class RequestAdminNotification extends ColonyAlertsNotification
{
    public RequestAdminNotification(Module owner)
    {
        super(owner);
    }

    public enum TimeOfDay {
        AM(9),
        Noon(12),
        PM(15);

        TimeOfDay(int hour)
        {
            this.hour = hour;
        }

        private final int hour;
    }

    @Override
    public String getName()
    {
        return "Service Request Alerts";
    }

    @Override
    public String getDescription()
    {
        return "This runs periodically during the day and sends alerts related to service requests.";
    }

    @Override
    public String getEmailSubject(Container c)
    {
        return "DCM Service Request Alerts: " + getDateTimeFormat(c).format(new Date());
    }

    @Override
    public String getCronString()
    {
        return "0 0 7,15 * * ?";
    }

    @Override
    public String getScheduleDescription()
    {
        return "daily at 7AM and 3PM";
    }

    @Override
    public HtmlString getHtmlBody(Container c, User u)
    {
        HtmlStringBuilder msg = HtmlStringBuilder.of();

        //Find today's date
        Date now = new Date();
        msg.append("This email is designed to summarize pending or scheduled requests, including potential problems with these requests like animals lacking assignment or blood draws that would place the animal above the allowable amount.  It was run on: ").append(getDateFormat(c).format(now)).append(" at ").append(AbstractEHRNotification._timeFormat.format(now)).unsafeAppend(".<p>");

        bloodDrawsOnDeadAnimals(c, u, msg);
        bloodDrawsOverLimit(c, u, msg, 1);
        incompleteRequests(c, u, "blood", "Blood Draw", msg);
        incompleteRequests(c, u, "drug", "Injection", msg);
        requestsNotAssignedToProject(c, u, "blood", "Blood Draw", msg);
        requestsNotAssignedToProject(c, u, "drug", "Injection", msg);
        findNonApprovedRequests(c, u, "blood", "Blood Draw", msg);
        findNonApprovedRequests(c, u, "drug", "Injection", msg);

        return msg.getHtmlString();
    }
}
