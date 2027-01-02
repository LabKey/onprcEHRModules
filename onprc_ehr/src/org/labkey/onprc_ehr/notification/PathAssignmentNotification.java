/*
 * Copyright (c) 2024-2026 LabKey Corporation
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

import org.labkey.api.data.ColumnInfo;
import org.labkey.api.data.Container;
import org.labkey.api.data.ContainerFilter;
import org.labkey.api.data.Results;
import org.labkey.api.data.ResultsImpl;
import org.labkey.api.data.TableInfo;
import org.labkey.api.data.TableSelector;
import org.labkey.api.ldk.notification.EmailLinks;
import org.labkey.api.module.Module;
import org.labkey.api.query.FieldKey;
import org.labkey.api.query.QueryService;
import org.labkey.api.security.User;
import org.labkey.api.util.DOM.Renderable;
import org.labkey.api.util.HtmlString;
import org.labkey.api.util.HtmlStringBuilder;
import org.labkey.api.view.ActionURL;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.labkey.api.util.DOM.Attribute.bgcolor;
import static org.labkey.api.util.DOM.B;
import static org.labkey.api.util.DOM.TD;
import static org.labkey.api.util.DOM.TR;
import static org.labkey.api.util.DOM.at;

/**
 * Created by kollil on 10/24/2019.
 */

public class PathAssignmentNotification extends ColonyAlertsNotification
{
    public PathAssignmentNotification(Module owner)
    {
        super(owner);
    }

    @Override
    public String getName()
    {
        return "Pathology Assignemnt Notification";
    }

    @Override
    public String getEmailSubject(Container c)
    {
        return "Animal assignment alerts for Pathology: " + getDateTimeFormat(c).format(new Date());
    }

    @Override
    public String getCronString()
    {
        return "0 0 9 ? * MON";

    }

    @Override
    public String getScheduleDescription()
    {
        return "every Monday at 9Am";
    }

    @Override
    public String getDescription()
    {
        return "The report is designed to send animal assignments data to pathology every Monday!";
    }

    @Override
    public HtmlString getHtmlBody(Container c, User u)
    {
        HtmlStringBuilder msg = HtmlStringBuilder.of();

        pathAssignmentAlert(c, u, msg);

        return msg.getHtmlString();
    }

    /**
     * Kollil, 11/05/2024 : Ticket # 11319, listing assignments made with release condition as 'terminal' with the anticipated release date. It could look something like this:
     * a. Query:    Assignment date = within the last 35 days, with 'projected release condition' = Terminal
     * b. Report:   Table with columns as attached (I created a custom view as an example, but you can include whatever info is relevant)
     **/
    private void pathAssignmentAlert(Container c, User u, final HtmlStringBuilder msg)
    {
        if (QueryService.get().getUserSchema(u, c, "study") == null)
        {
            msg.unsafeAppend("<b>Warning: The study schema has not been enabled in this folder, so the alert cannot run!<p><hr>");
            return;
        }
        //assignments query
        TableInfo ti = QueryService.get().getUserSchema(u, c, "study").getTable("pathAssignmentData", ContainerFilter.Type.AllFolders.create(c, u));
        TableSelector ts = new TableSelector(ti, null, null);
        long count = ts.getRowCount();

        //Get num of rows
        if (count > 0)
        {
            msg.unsafeAppend("<b>").append(count).unsafeAppend(" assignments found with projected release condition = Terminal in the last 35 days:</b>");
            ActionURL url = getExecuteQueryUrl(c, "study", "pathAssignmentData", null);
            url.addParameter("query.containerFilterName", "AllFolders");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view the assignments in PRIME", url)).unsafeAppend("</p>\n");
            msg.unsafeAppend("<hr>");
        }
        else
        {
            msg.unsafeAppend("<b> There are no assignments found with projected release condition = Terminal in the last 35 days </b>");
            msg.unsafeAppend("<hr>");
        }

        //Display the daily report in the email
        if (count > 0)
        {
            Set<FieldKey> columns = new HashSet<>();
            columns.add(FieldKey.fromString("Id"));
            columns.add(FieldKey.fromString("Sex"));
            columns.add(FieldKey.fromString("AgeInYearsRounded"));
            columns.add(FieldKey.fromString("project"));
            columns.add(FieldKey.fromString("Investigator"));
            columns.add(FieldKey.fromString("Title"));
            columns.add(FieldKey.fromString("date"));
            columns.add(FieldKey.fromString("enddate"));
            columns.add(FieldKey.fromString("projectedRelease"));
            columns.add(FieldKey.fromString("projectedReleaseCondition"));
            columns.add(FieldKey.fromString("assignCondition"));
            columns.add(FieldKey.fromString("releaseCondition"));

            final Map<FieldKey, ColumnInfo> colMap = QueryService.get().getColumns(ti, columns);
            TableSelector ts2 = new TableSelector(ti, colMap.values(), null, null);

            msg.unsafeAppend("<hr><b>Assignments:</b><br><br>\n");
            final List<Renderable> rows = new ArrayList<>();
            ts2.forEach(object -> {
                Results rs = new ResultsImpl(object, colMap);
                ActionURL url = getParticipantURL(c, rs.getString("Id"));

                rows.add(TR(at(bgcolor, "#FFFACD"), TD(B(EmailLinks.link(rs.getString("Id"), url))),
                    textCells(rs, "Sex", "AgeInYearsRounded", "project", "Investigator", "Title", "date", "enddate", "projectedRelease", "projectedReleaseCondition", "assigncondition", "releasecondition")));
            });

            msg.append(colorHeaderTable("#FFD700", List.of("Id", "Sex", "Age (Years, Rounded)", "Center Project", "Investigator", "Title", "Assign Date", "Release Date", "Projected Release Date", "Projected Release Condition", "Condition At Assignment", "Condition At Release"), rows));
        }
    }
}
