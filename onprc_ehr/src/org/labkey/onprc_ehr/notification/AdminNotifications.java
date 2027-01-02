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

import org.labkey.api.data.Container;
import org.labkey.api.data.ContainerFilter;
import org.labkey.api.data.Sort;
import org.labkey.api.data.TableInfo;
import org.labkey.api.data.TableSelector;
import org.labkey.api.ldk.notification.EmailLinks;
import org.labkey.api.module.Module;
import org.labkey.api.query.FieldKey;
import org.labkey.api.query.QueryService;
import org.labkey.api.security.User;
import org.labkey.api.data.ColumnInfo;
import org.labkey.api.data.Results;
import org.labkey.api.data.ResultsImpl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.labkey.api.util.DOM.Renderable;
import org.labkey.api.util.HtmlString;
import org.labkey.api.util.HtmlStringBuilder;
import org.labkey.api.view.ActionURL;

import static org.labkey.api.util.DOM.Attribute.style;
import static org.labkey.api.util.DOM.B;
import static org.labkey.api.util.DOM.TD;
import static org.labkey.api.util.DOM.TR;
import static org.labkey.api.util.DOM.at;

/**
 * User: bimber
 * Date: 4/5/13
 * Time: 2:25 PM
 */
public class AdminNotifications extends ColonyAlertsNotification
{
    public AdminNotifications(Module owner)
    {
        super(owner);
    }

    @Override
    public String getName()
    {
        return "Admin Notifications";
    }

    @Override
    public String getEmailSubject(Container c)
    {
        return "Admin Notification: " + getDateTimeFormat(c).format(new Date());
    }

    @Override
    public String getCronString()
    {
        return "0 0 6 * * ?";
    }

    @Override
    public String getScheduleDescription()
    {
        return "every day at 6:00AM";
    }

    @Override
    public String getDescription()
    {
        return "The report is designed to provide admin notifications";
    }

    @Override
    public HtmlString getHtmlBody(Container c, User u)
    {
        HtmlStringBuilder msg = HtmlStringBuilder.of();

        //Find today's date
        Date now = new Date();
        msg.append("This email contains Admin alerts. It was run on: ").append(getDateFormat(c).format(now)).append(" at ").append(_timeFormat.format(now)).unsafeAppend("<br><br><p>");

        MedsEndDateAlert(c, u, msg, new Date());
        return msg.getHtmlString();
    }

    private void MedsEndDateAlert(Container c, User u, final HtmlStringBuilder msg, final Date maxDate)
    {
        if (QueryService.get().getUserSchema(u, c, "onprc_ehr") == null) {
            msg.unsafeAppend("<b>Warning: The study schema has not been enabled in this folder, so the alert cannot run!<p><hr>");
            return;
        }

        //Daily meds query
        TableInfo ti = QueryService.get().getUserSchema(u, c, "onprc_ehr").getTable("MedsEndDateAlert", ContainerFilter.Type.AllFolders.create(c, u));
        TableSelector ts = new TableSelector(ti, null, new Sort("date"));
        long count = ts.getRowCount();
        if (count == 0) {
            msg.unsafeAppend("No treatment orders found with missing end date except the following approved list:" +
                    " <br>1. E-85760 (Medroxyprogesterone injectable 150mg/ml) " +
                    " <br>2. E-Y7735 (Diet - Weekly Multivitamin)" +
                    " <br>3. E-X0500 (Diet, L-Phyto (Low-phytoestrogen)) " +
                    " <br>4. E-Y9750 (Diet, 5047 High Protein, Jumbo) " +
                    " <br>5. E-X1380 (Diet Daily (Non-standard), 5LOP (TAD)) " +
                    " <br>6. E-YYY85 (5000 Chow) <hr>");
        }
        else if (count > 0)
        {
            //Display the report link on the notification page
            msg.unsafeAppend("<br>").append(count).append(" treatment order(s) found with missing end dates. ");
            msg.append(EmailLinks.link("Click here to view the Medications/Diets in a grid view", getExecuteQueryUrl(c, "onprc_ehr", "MedsEndDateAlert", null))).append("\n");
            msg.unsafeAppend("<hr>");

            //Display the report in the email
            Set<FieldKey> columns = new HashSet<>();
            columns.add(FieldKey.fromString("Id"));
            columns.add(FieldKey.fromString("date"));
            columns.add(FieldKey.fromString("enddate"));
            columns.add(FieldKey.fromString("frequency"));
            columns.add(FieldKey.fromString("treatmenttimes"));
            columns.add(FieldKey.fromString("project"));
            columns.add(FieldKey.fromString("code"));
            columns.add(FieldKey.fromString("volumewithunits"));
            columns.add(FieldKey.fromString("concentrationwithunits"));
            columns.add(FieldKey.fromString("amountwithunits"));
            columns.add(FieldKey.fromString("route"));
            columns.add(FieldKey.fromString("performedby"));
            columns.add(FieldKey.fromString("remark"));
            columns.add(FieldKey.fromString("reason"));
            columns.add(FieldKey.fromString("modifiedby"));
            columns.add(FieldKey.fromString("modified"));
            columns.add(FieldKey.fromString("category"));
            columns.add(FieldKey.fromString("qcstate"));
            columns.add(FieldKey.fromString("taskid"));

            final Map<FieldKey, ColumnInfo> colMap = QueryService.get().getColumns(ti, columns);
            TableSelector ts2 = new TableSelector(ti, colMap.values(), null, new Sort("date"));

            final List<Renderable> rows = new ArrayList<>();
            ts2.forEach(object -> {
                Results rs = new ResultsImpl(object, colMap);
                ActionURL url = getParticipantURL(c, rs.getString("Id"));

                rows.add(TR(TD(at(style, CELL_BORDER), B(EmailLinks.link(rs.getString("Id"), url))),
                    borderedCells(rs, "date", "enddate", "frequency", "treatmentTimes", "project", "code", "volumewithunits", "concentrationwithunits", "amountwithunits", "route", "performedby", "remark", "reason", "modifiedby", "modified", "category", "qcstate", "taskid")));
            });

            msg.append(colorHeaderTable(TABLE_STYLE + " " + CELL_BORDER, "#00FF7F", List.of("Id", "Begin Date", "End Date", "Frequency", "Times", "Charge To", "Treatment", "Volume", "Concentration", "Amount", "Route", "Ordered By", "Remark", "Reason", "Modified By", "Modified Date", "Category", "QCState", "Task Id"), rows));
        }

    }

}

