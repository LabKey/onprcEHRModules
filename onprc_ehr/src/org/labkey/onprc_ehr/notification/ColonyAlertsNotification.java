/*
 * Copyright (c) 2013-2026 LabKey Corporation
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

import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;
import org.labkey.api.data.Aggregate;
import org.labkey.api.data.ColumnInfo;
import org.labkey.api.data.CompareType;
import org.labkey.api.data.Container;
import org.labkey.api.data.ContainerFilter;
import org.labkey.api.data.DbScope;
import org.labkey.api.data.Results;
import org.labkey.api.data.ResultsImpl;
import org.labkey.api.data.SQLFragment;
import org.labkey.api.data.Selector;
import org.labkey.api.data.SimpleFilter;
import org.labkey.api.data.Sort;
import org.labkey.api.data.SqlSelector;
import org.labkey.api.data.TableInfo;
import org.labkey.api.data.TableSelector;
import org.labkey.api.ehr.EHRService;
import org.labkey.api.ehr.notification.AbstractEHRNotification;
import org.labkey.api.ldk.notification.EmailLinks;
import org.labkey.api.module.Module;
import org.labkey.api.query.FieldKey;
import org.labkey.api.query.QueryDefinition;
import org.labkey.api.query.QueryException;
import org.labkey.api.query.QueryService;
import org.labkey.api.query.UserSchema;
import org.labkey.api.security.User;
import org.labkey.api.util.DOM;
import org.labkey.api.util.DOM.Renderable;
import org.labkey.api.util.HtmlString;
import org.labkey.api.util.HtmlStringBuilder;
import org.labkey.api.util.PageFlowUtil;
import org.labkey.api.view.ActionURL;
import org.labkey.onprc_ehr.ONPRC_EHRManager;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import static org.labkey.api.util.DOM.Attribute.bgcolor;
import static org.labkey.api.util.DOM.Attribute.border;
import static org.labkey.api.util.DOM.Attribute.style;
import static org.labkey.api.util.DOM.B;
import static org.labkey.api.util.DOM.TABLE;
import static org.labkey.api.util.DOM.TD;
import static org.labkey.api.util.DOM.TR;
import static org.labkey.api.util.DOM.at;

/**
 * User: bbimber
 * Date: 7/14/12
 * Time: 3:16 PM
 */
public class ColonyAlertsNotification extends AbstractEHRNotification
{
    public ColonyAlertsNotification(Module owner)
    {
        super(owner);
    }

    @Override
    public String getName()
    {
        return "Colony Alerts";
    }

    @Override
    public String getEmailSubject(Container c)
    {
        return "Daily Colony Alerts: " + getDateTimeFormat(c).format(new Date());
    }

    @Override
    public String getCronString()
    {
        return "0 0 6 * * ?";
    }

    @Override
    public String getScheduleDescription()
    {
        return "every day at 6AM";
    }

    @Override
    public String getDescription()
    {
        return "The report is designed to identify potential problems with the colony, primarily related to weights, housing and assignments.";
    }

    @Override
    public HtmlString getHtmlBody(final Container c, User u)
    {
        final HtmlStringBuilder msg = HtmlStringBuilder.of();

        //Find today's date
        Date now = new Date();
        msg.append("This email contains a series of automatic alerts about the colony.  It was run on: ").append(getDateFormat(c).format(now)).append(" at ").append(AbstractEHRNotification._timeFormat.format(now)).unsafeAppend(".<p>");

        //assignments
        doAssignmentChecks(c, u, msg);
        assignmentsWithoutReleaseCondition(c, u, msg);
        getU42Assignments(c, u, msg);
        doDuplicateResourceCheck(c, u, msg);
        doCandidateChecks(c, u, msg);

        //housing
        roomsWithMixedViralStatus(c, u, msg);
        livingAnimalsWithoutHousing(c, u, msg);
        livingAnimalsBornDead(c, u, msg);
        nonContiguousHousing(c, u, msg);
        roomsWithoutInfo(c, u, msg);
        multipleHousingRecords(c, u, msg);
        deadAnimalsWithActiveHousing(c, u, msg);

        //clinical
        deadAnimalsWithActiveCases(c, u, msg);
        deadAnimalsWithActiveFlags(c, u, msg);
        deadAnimalsWithActiveNotes(c, u, msg);
        deadAnimalsWithActiveGroups(c, u, msg);
        deadAnimalsWithActiveTreatments(c, u, msg);
        deadAnimalsWithActiveProblems(c, u, msg);
        hospitalAnimalsWithoutCase(c, u, msg);

        //blood draws
        bloodDrawsOnDeadAnimals(c, u, msg);
        bloodDrawsOverLimit(c, u, msg, 3);

        //misc
        demographicsWithoutGender(c, u, msg);
        getGeographicOriginConflicts(c, u, msg);

        incompleteBirthRecords(c, u, msg);
        birthRecordsWithoutDemographics(c, u, msg);
        deathRecordsWithoutDemographics(c, u, msg);
        demographicsDeathMismatch(c, u, msg);
        demographicsBirthMismatch(c, u, msg);
        demographicsBirthDetailsMismatch(c, u, msg);
        infantsNotAssignedToDamGroup(c, u, msg);
        infantsNotAssignedToDamSPF(c, u, msg);
        birthRecordsNotMatchingHousing(c, u, msg);
        duplicateGroupMembership(c, u, msg);
        suspiciousMedications(c, u, msg);

        //Flags
        duplicateFlags(c, u, msg);
        // Added by Kollil 9/5/23
        BCGVaccineFlags(c,u,msg);

        //notes
        notesEndingToday(c, u, msg, null, null);



        return msg.getHtmlString();
    }

    protected void doHousingChecks(final Container c, User u, final HtmlStringBuilder msg)
    {
        cagesWithoutDimensions(c, u, msg);
        cageReviewErrors(c, u, msg, true, "The Guide");
        cageReviewWarnings(c, u, msg, false, "The Guide");
        roomsWithoutInfo(c, u, msg);
        multipleHousingRecords(c, u, msg);
        deadAnimalsWithActiveHousing(c, u, msg);
        livingAnimalsWithoutHousing(c, u, msg);
        housedInUnavailableCages(c, u, msg);
        roomsReportingNegativeCagesAvailable(c, u, msg);

        animalGroupsAcrossRooms(c, u, msg);
        nonContiguousHousing(c, u, msg);
        infantsNotWithMother(c, u, msg);
    }

    protected void doAssignmentChecks(final Container c, User u, final HtmlStringBuilder msg)
    {
        deadAnimalsWithActiveAssignments(c, u, msg);
        assignmentsWithoutValidProtocol(c, u, msg);
        assignmentsWithEndedProject(c, u, msg);
        projectsWithExpiredProtocol(c, u, msg);
        duplicateAssignments(c, u, msg);
        protocolsWithFutureApproveDates(c, u, msg);
//        protocolsOverLimit(c, u, msg); Kollil, 2/12/2023: This warning is removed as per Tkt #9095 request
//        assignmentsProjectedToday(c, u, msg); Kollil, 2/12/2023: This warning is removed as per Tkt #9095 request
//        assignmentsProjectedTomorrow(c, u, msg); Kollil, 2/12/2023: This warning is removed as per Tkt #9095 request
        protocolsWithAnimalsExpiringSoon(c, u, msg);
    }

    protected void doDuplicateResourceCheck(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/activeAssignments/numResourceAssignments"), 1, CompareType.GT);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("demographics"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" animals assigned to more than 1 center resource.  This will cause problems for lease fees and per diems.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "demographics", null, filter))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void doCandidateChecks(final Container c, User u, final HtmlStringBuilder msg)
    {
        candidatesWithAssignments(c, u, msg);
        candidatesWithGroups(c, u, msg);
        candidatesForLongTime(c, u, msg);
    }

    protected void candidatesForLongTime(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("isActive"), true, CompareType.EQUAL);
        filter.addCondition(FieldKey.fromString("daysElapsed"), 180, CompareType.GTE);
        filter.addCondition(FieldKey.fromString("flag/category"), "Assign Alias", CompareType.EQUAL);
        filter.addCondition(FieldKey.fromString("flag/value"), ONPRC_EHRManager.AUC_RESERVED, CompareType.NEQ_OR_NULL);

        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("flags"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            //Changed the num of days by Kollil in Aug, 2026. Refer to tkt #15129
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" flags for assignment aliases/candidates that have been active for more than 180 days.  This may indicate these flags should be ended.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "flags", null, filter))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void candidatesWithAssignments(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/activeAssignments/projects"), ONPRC_EHRManager.AUC_RESERVED + ";" + ONPRC_EHRManager.PENDING_ASSIGNMENT, CompareType.CONTAINS_ONE_OF);
        filter.addCondition(FieldKey.fromString("Id/activeAssignments/numActiveAssignments"), 0, CompareType.GT);

        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("demographics"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).append(" animals which are flagged as ").append(ONPRC_EHRManager.AUC_RESERVED).append(" or ").append(ONPRC_EHRManager.PENDING_ASSIGNMENT).unsafeAppend(", yet they are actively assigned to another project.  This may indicate the assignment candidate flags need to be removed.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "demographics", "By Location", filter))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void candidatesWithGroups(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/activeAnimalGroups/groups"), ONPRC_EHRManager.PENDING_SOCIAL_GROUP, CompareType.CONTAINS);
        filter.addCondition(FieldKey.fromString("Id/activeAnimalGroups/totalGroups"), 0, CompareType.GT);

        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("demographics"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).append(" animals which are flagged as ").append(ONPRC_EHRManager.PENDING_SOCIAL_GROUP).unsafeAppend(", yet they are actively assigned to an animal group.  This may indicate the assignment candidate flags need to be removed.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "demographics", "By Location", filter))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    /**
     * Finds all occupied cages without dimensions, or cages lacking row/col classification
     */
    protected void cagesWithoutDimensions(final Container c, User u, final HtmlStringBuilder msg)
    {
        TableSelector ts = new TableSelector(getEHRSchema(c, u).getTable("missingCages"));
        if (ts.getRowCount() > 0)
        {
            msg.unsafeAppend("<b>WARNING: The following cages have animals, but do not have known dimensions:</b><br>\n");
            ts.forEach(rs -> msg.append(rs.getString("room")).append("/").append(rs.getString("cage")).unsafeAppend("<br>\n"));

            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view the problem cages", getExecuteQueryUrl(c, "ehr", "missingCages", null))).unsafeAppend("</p>\n");
            msg.unsafeAppend("<hr>\n");
        }

        TableSelector ts2 = new TableSelector(getEHRLookupsSchema(c, u).getTable("cagesMissingColumn"));
        if (ts2.getRowCount() > 0)
        {
            msg.unsafeAppend("<b>WARNING: The following cages do have have their row/column specified:</b><br>\n");
            ts2.forEach(rs -> msg.append(rs.getString("cage")).unsafeAppend("<br>\n"));

            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view the problem cages", getExecuteQueryUrl(c, "ehr", "cagesMissingColumn", null))).unsafeAppend("</p>\n");
            msg.unsafeAppend("<hr>\n");
        }
    }

    /**
     * Finds all rooms reporting a negative number for available cages
     */
    protected void roomsReportingNegativeCagesAvailable(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("CagesEmpty"), 0, CompareType.LT);
        TableSelector ts = new TableSelector(getEHRLookupsSchema(c, u).getTable("roomUtilization"), filter, null);
        if (ts.getRowCount() > 0)
        {
            msg.unsafeAppend("<b>WARNING: The following rooms report a negative number for available cages.  This probably means there is a problem in the cage divider configuration, or an animal is listed as being housed in the higher-numbered cage of a joined pair:</b><br>\n");
            ts.forEach(rs -> msg.append(rs.getString("room")).unsafeAppend("<br>\n"));

            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view the problem rooms", getExecuteQueryUrl(c, "ehr_lookups", "roomUtilization", null).addParameter("query.CagesEmpty~lt", "0"))).unsafeAppend("</p>\n");
            msg.unsafeAppend("<hr>\n");
        }
    }

    /**
     * Kollil, Jan, 2026 :
     * Refer tkt# 14114 for more details
     * Alert title: WARNING: There are [x total] mismatches of observed and genetic dam data requiring review
     * Format: Table
     * 4 columns: Animal Id, Area, Genetic dam, Observed dam
     * Alert criteria:
     * 1. One genetic dam per animal
     * 2. Included Alive + Dead animals
     * 3. Excludes animals that have a foster dam
     * 4. Excludes rows where observedDam or geneticDam IS BLANK
     * 5. Keeps only mismatches between observed and genetic dams
     * 6. Excludes old parentage entries, enddate IS BLANK
     */
    protected void mismatchedObservedAndGeneticDam(final Container c, User u, final HtmlStringBuilder msg)
    {
        if (QueryService.get().getUserSchema(u, c, "study") == null) {
            msg.unsafeAppend("<b>Warning: The study schema has not been enabled in this folder, so the alert cannot run.<p><hr>");
            return;
        }

        //Dam mismatch query
        TableInfo ti = QueryService.get().getUserSchema(u, c, "study").getTable("ParentageDamMismatch", ContainerFilter.Type.AllFolders.create(c, u));
        TableSelector ts = new TableSelector(ti, null, null);
        long count = ts.getRowCount();

        //Get num of rows
        if (count > 0) {
            msg.unsafeAppend("<b> WARNING: There are ").append(count).unsafeAppend(" mismatches of observed and genetic dam data requiring review.</b>");
            msg.append(EmailLinks.link(" Click here to view them in a grid", getExecuteQueryUrl(c, "study", "ParentageDamMismatch", null).addParameter("query.containerFilterName", "AllFolders"))).append("\n");

            //Display the report in the email
            Set<FieldKey> columns = new HashSet<>();
            columns.add(FieldKey.fromString("Id"));
            columns.add(FieldKey.fromString("area"));
            columns.add(FieldKey.fromString("geneticdam"));
            columns.add(FieldKey.fromString("observeddam"));

            final Map<FieldKey, ColumnInfo> colMap = QueryService.get().getColumns(ti, columns);
            TableSelector ts2 = new TableSelector(ti, colMap.values(), null, null);

            msg.unsafeAppend("<br><br>\n");
            final List<Renderable> rows = new ArrayList<>();
            ts2.forEach(object -> {
                Results rs = new ResultsImpl(object, colMap);
                ActionURL url = getParticipantURL(c, rs.getString("Id"));

                rows.add(TR(TD(B(EmailLinks.link(rs.getString("Id"), url))),
                    textCells(rs, "area", "geneticdam", "observeddam")));
            });

            msg.append(colorHeaderTable("#FFFACD", List.of("Id", "Area", "Genetic Dam", "Observed Dam"), rows));
        }
        else {
            msg.unsafeAppend("<b> There are NO mismatches of observed and genetic dam data. </b>");
        }
        msg.unsafeAppend("<hr>\n");
    }
    //End of Dam mismatch report

    /**
     * Finds all rooms with animals of mixed viral status
     * Modified by Kollil, 2/17/2023
     */
    protected void roomsWithMixedViralStatus(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("distinctStatuses"), 1 , CompareType.GT);
        //Removing the filter as per the user request, Refer tkt #8418
        //As per ticket the techs want to see all the locations without exclusion in the email notification.
        //filter.addCondition(FieldKey.fromString("room/housingCondition/value"), "ABSL2+;Sequester/Containment;ABSL3", CompareType.CONTAINS_NONE_OF);

        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("housingMixedViralStatus"), filter, new Sort("area,room"));
        long count = ts.getRowCount();
        if (count > 0)
        {
            //commenting out this line,
            //msg.append("<b>WARNING: The following " + count + " room(s) have animals with mixed viral statuses, excluding ABSL2+,Sequester/Containment, and ABSL3 rooms:</b><p></p>\n");
            msg.unsafeAppend("<b>WARNING: The following ").append(count).unsafeAppend(" room(s) have animals with mixed viral statuses.</b><p></p>\n");
            msg.append(EmailLinks.link("Click here to view this list", getExecuteQueryUrl(c, "study", "housingMixedViralStatus", null).addParameter("query.distinctStatuses~gt", "1"))).unsafeAppend("<p/>\n");

            final List<Renderable> rows = new ArrayList<>();
            ts.forEach(rs -> {
                HtmlString status = formatMultiLineSummary(rs.getString("viralStatuses"));
                String area = rs.getString("area");
                String room = rs.getString("room");
                ActionURL url = getExecuteQueryUrl(c, "study", "demographics", "By Location").addParameter("query.Id/curLocation/room~eq", room);
                rows.add(TR(
                    TD(at(style, "vertical-align:top;"), area),
                    TD(at(style, "vertical-align:top;"), EmailLinks.link(Objects.toString(room, "") + ":", url)),
                    TD(EmailLinks.link(status, url))));
            });
            msg.append(TABLE(at(border, 1, style, TABLE_STYLE), rows));
            msg.unsafeAppend("<hr>\n");
        }
    }

//    /**
//     * Finds all rooms with animals of mixed viral status
//     */
//    protected void roomsWithMixedViralStatus(final Container c, User u, final StringBuilder msg)
//    {
//        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("distinctStatuses"), 1 , CompareType.GT);
//        filter.addCondition(FieldKey.fromString("room/housingCondition/value"), "ABSL2+;Sequester/Containment;ABSL3", CompareType.CONTAINS_NONE_OF);
//
//        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("housingMixedViralStatus"), filter, new Sort("area,room"));
//        long count = ts.getRowCount();
//        if (count > 0)
//        {
//            msg.append("<b>WARNING: The following " + count + " rooms have animals with mixed viral statuses, excluding ABSL2+,Sequester/Containment, and ABSL3 rooms:</b><p></p>\n");
//            msg.append("<a href='" + getExecuteQueryUrl(c, "study", "housingMixedViralStatus", null) + "&query.distinctStatuses~gt=1'>Click here to view this list</a><p/>\n");
//
//            msg.append("<table border=1 style='border-collapse: collapse;'>\n");
//            ts.forEach(new TableSelector.ForEachBlock<ResultSet>()
//            {
//                @Override
//                public void exec(ResultSet rs) throws SQLException
//                {
//                    String status = rs.getString("viralStatuses");
//                    if (status != null)
//                    {
//                        status = status.replaceAll("\\)\n", ")<br>");
//                        status = status.replaceAll("\n", " / ");
//                    }
//
//                    String area = rs.getString("area");
//                    String room = rs.getString("room");
//                    String url = getExecuteQueryUrl(c, "study", "demographics", "By Location") + "&query.Id/curLocation/room~eq=" + room;
//                    msg.append("<tr><td style='vertical-align:top;'>" + area + "</td><td style='vertical-align:top;'><a href='" + url + "'>" + room + ":</a></td><td><a href='" + url + "'>" + status + "</a></td></tr>\n");
//                }
//            });
//            msg.append("</table>\n");
//            msg.append("<hr>\n");
//        }
//    }

    /**
     * Finds all occupied rooms without a record in ehr_lookups.rooms
     */
    protected void roomsWithoutInfo(final Container c, User u, final HtmlStringBuilder msg)
    {
        TableSelector ts = new TableSelector(getEHRSchema(c, u).getTable("missingRooms"));
        if (ts.getRowCount() > 0)
        {
            msg.unsafeAppend("<b>WARNING: The following rooms have animals, but do not have a record in the rooms table:</b><br>\n");
            ts.forEach(rs -> msg.append(rs.getString("room")).unsafeAppend("<br>\n"));

            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view the problem rooms", getExecuteQueryUrl(c, "ehr", "missingRooms", null))).unsafeAppend("</p>\n");
            msg.unsafeAppend("<hr>\n");
        }
    }

    protected void livingAnimalsWithoutWeight(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("calculated_status"), "Alive");
        filter.addCondition(FieldKey.fromString("Id/MostRecentWeight/MostRecentWeightDate"), null, CompareType.ISBLANK);
        //Added by Kolli1, 6/11. Excluding the Guinea pigs & Rabbits and showing only primates
        //filter.addCondition(FieldKey.fromString("Id/demographics/species/common"), "GUINEA PIG+;RABBIT", CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("Id/demographics/species/common"), "GUINEA PIG", CompareType.NEQ);

        Sort sort = new Sort(getStudy(c).getSubjectColumnName());

        TableInfo ti = getStudySchema(c, u).getTable("Demographics");
        List<FieldKey> colKeys = new ArrayList<>();
        colKeys.add(FieldKey.fromString(getStudy(c).getSubjectColumnName()));
        colKeys.add(FieldKey.fromString("Id/age/AgeFriendly"));
        final Map<FieldKey, ColumnInfo> columns = QueryService.get().getColumns(ti, colKeys);

        TableSelector ts = new TableSelector(ti, columns.values(), filter, sort);
        if (ts.getRowCount() > 0)
        {
            msg.unsafeAppend("<b>WARNING: The following animals do not have a weight:</b><br>\n");
            ts.forEach(rs -> {
                Results results = new ResultsImpl(rs, columns);
                msg.append(rs.getString(getStudy(c).getSubjectColumnName()));
                String age = results.getString(FieldKey.fromString("Id/age/AgeFriendly"));
                if (age != null)
                    msg.append(" (Age: ").append(age).append(")");

                msg.unsafeAppend("<br>\n");
            });

            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view these animals", getExecuteQueryUrl(c, "study", "Demographics", null).addParameter("query.calculated_status~eq", "Alive").addParameter("query.Id/MostRecentWeight/MostRecentWeightDate~isblank", ""))).unsafeAppend("</p>\n");
            msg.unsafeAppend("<hr>\n");
        }
    }

    protected void multipleHousingRecords(final Container c, User u, final HtmlStringBuilder msg)
    {
        //then we find all living animals with multiple active housing records:
        Sort sort = new Sort(getStudy(c).getSubjectColumnName());
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("housingProblems"), null, sort);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" animals with multiple active housing records:</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view these animals", getExecuteQueryUrl(c, "study", "housingProblems", null))).unsafeAppend("</p>\n");
        }
    }

    protected void deadAnimalsWithActiveHousing(final Container c, User u, final HtmlStringBuilder msg)
    {
        //we find open housing records where the animal is not alive
        Sort sort = new Sort(getStudy(c).getSubjectColumnName());
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/Dataset/Demographics/calculated_status"), "Alive", CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("enddate"), null, CompareType.ISBLANK);
        //Added by Kolli1, 6/11. Excluding the Guinea pigs & Rabbits and showing only primates
        //filter.addCondition(FieldKey.fromString("Id/demographics/species/common"), "GUINEA PIG+;RABBIT", CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("Id/demographics/species/common"), "GUINEA PIG", CompareType.NEQ);

        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("Housing"), filter, sort);
        long count = ts.getRowCount();
        if (count > 0)
        {
	        msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" active housing records where the animal is not alive:</b><br>\n");

            ts.forEach(rs -> msg.append(rs.getString(getStudy(c).getSubjectColumnName())).unsafeAppend("<br>\n"));

            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "Housing", null).addParameter("query.enddate~isblank", "").addParameter("query.Id/Dataset/Demographics/calculated_status~neqornull", "Alive"))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void livingAnimalsWithoutHousing(final Container c, User u, final HtmlStringBuilder msg)
    {
        //we find living animals without an active housing record
        Sort sort = new Sort(getStudy(c).getSubjectColumnName());
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("calculated_status"), "Alive");
        filter.addCondition(FieldKey.fromString("Id/curLocation/room/room"), null, CompareType.ISBLANK);
        //Added by Kolli1, 6/11. Excluding the Guinea pigs & Rabbits and showing only primates
        //filter.addCondition(FieldKey.fromString("Id/demographics/species/common"), "GUINEA PIG+;RABBIT", CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("Id/demographics/species/common"), "GUINEA PIG", CompareType.NEQ);

        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("Demographics"), filter, sort);
        long count = ts.getRowCount();
        if (count > 0)
        {
	        msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" living animals without an active housing record:</b><br>\n");

            ts.forEach(rs -> msg.append(rs.getString(getStudy(c).getSubjectColumnName())).unsafeAppend("<br>\n"));

            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "Demographics", null).addParameter("query.Id/curLocation/room/room~isblank", "").addParameter("query.Id/Dataset/Demographics/calculated_status~eq", "Alive"))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void livingAnimalsBornDead(final Container c, User u, final HtmlStringBuilder msg)
    {
        Sort sort = new Sort(getStudy(c).getSubjectColumnName());
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("calculated_status"), "Alive");
        filter.addCondition(FieldKey.fromString("Id/birth/birth_condition/alive"), false, CompareType.EQUAL);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("Demographics"), filter, sort);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" animals listed as living, but have a birth type indicating they were born dead:</b><br>\n");

            ts.forEach(rs -> msg.append(rs.getString(getStudy(c).getSubjectColumnName())).unsafeAppend("<br>\n"));

            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "Demographics", null, filter))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    /**
     * find all living animals without active assignments
     */
    protected void animalsLackingAssignments(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/activeAssignments/numActiveAssignments"), 0, CompareType.EQUAL);
        filter.addCondition(FieldKey.fromString("Id/Demographics/calculated_status"), "Alive", CompareType.EQUAL);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("Demographics"), Collections.singleton("Id"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" living animals without any active assignments:</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "Demographics", null).addParameter("query.Id/activeAssignments/numActiveAssignments~eq", "0").addParameter("query.Id/Demographics/calculated_status~eq", "Alive"))).unsafeAppend("<br>\n\n");
        }
    }

    protected void deadAnimalsWithActiveAssignments(final Container c, User u, final HtmlStringBuilder msg)
    {
        //then we find all records with problems in the calculated_status field
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/Dataset/Demographics/calculated_status"), "Alive", CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("isActive"), true, CompareType.EQUAL);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("Assignment"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" active assignments for animals not currently at the center.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "Assignment", null).addParameter("query.isActive~eq", "true").addParameter("query.Id/Dataset/Demographics/calculated_status~neqornull", "Alive"))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void deadAnimalsWithActiveCases(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/Dataset/Demographics/calculated_status"), "Alive", CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("isOpen"), true, CompareType.EQUAL);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("Cases"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" active cases or cases under review for animals not currently at the center.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "Cases", null).addParameter("query.isActive~eq", "true").addParameter("query.Id/Dataset/Demographics/calculated_status~neqornull", "Alive"))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void infantsNotAssignedToDamGroup(final Container c, User u, final HtmlStringBuilder msg)
    {
        int duration = 30;
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("matchesDamGroup"), false, CompareType.EQUAL);
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DATE, -1 * duration);
        filter.addCondition(FieldKey.fromString("birth"), cal.getTime(), CompareType.DATE_GTE);

        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("animalGroupInfantsNotAssigned"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).append(" infants born within the last ").append(duration).unsafeAppend(" days that are not assigned to the same group as their dam on the date of birth.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "animalGroupInfantsNotAssigned", null).addParameter("query.matchesDamGroup~eq", "false").addParameter("query.birth~dategte", "-" + duration + "d"))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void birthRecordsNotMatchingHousing(final Container c, User u, final HtmlStringBuilder msg)
    {
        int duration = 30;
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DATE, -1 * duration);
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("date"), cal.getTime(), CompareType.DATE_GTE);

        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("birthHousingDiscrepancies"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).append(" birth records within the last ").append(duration).unsafeAppend(" days that list a room, but the housing record does not match this.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "birthHousingDiscrepancies", null, filter))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void infantsNotAssignedToDamSPF(final Container c, User u, final HtmlStringBuilder msg)
    {
        int duration = 30;
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("matchesDamStatus"), false, CompareType.EQUAL);
        filter.addCondition(FieldKey.fromString("dam"), null, CompareType.NONBLANK);

//        Added: 6-21-2017  R.Blasa
        filter.addCondition(FieldKey.fromString("dam"), "", CompareType.NEQ);

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DATE, -1 * duration);
        filter.addCondition(FieldKey.fromString("birth"), cal.getTime(), CompareType.DATE_GTE);

        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("infantSPFStatusDiscrepancies"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).append(" infants born within the last ").append(duration).unsafeAppend(" days that do not have the same SPF status as their dam.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "infantSPFStatusDiscrepancies", null, filter))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    /**
     * find any active assignment where the project lacks a valid protocol
     */
    protected void assignmentsWithoutValidProtocol(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("isActive"), true, CompareType.EQUAL);
        filter.addCondition(FieldKey.fromString("project/protocol"), null, CompareType.ISBLANK);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("Assignment"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" active assignments to a project without a valid protocol.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "Assignment", null).addParameter("query.isActive~eq", "true").addParameter("query.project/protocol~isblank", ""))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void assignmentsWithEndedProject(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("activeAssignments/activeAssignments"), 0, CompareType.GT);
        filter.addCondition(FieldKey.fromString("enddateCoalesced"), "-0d", CompareType.DATE_LT);
        TableSelector ts = new TableSelector(getEHRSchema(c, u).getTable("project"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" projects with active assignments that list an end date.  This is either an error in that project, or indicates these monkeys should be reassigned.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "ehr", "project", null, filter))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    /**
     * find any active assignment where the project lacks a valid protocol
     */
    //TODO GH Issue 1575: depends on ehr.protocol renewalDate, which has no PostgreSQL equivalent, so this never runs.
    protected void projectsWithExpiredProtocol(final Container c, User u, final HtmlStringBuilder msg)
    {
        TableInfo ti = getEHRSchema(c, u).getTable("project");
        if (!ti.getSqlDialect().isSqlServer())
        {
            return;
        }

        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("enddateCoalesced"), "+0d", CompareType.DATE_GTE);
        filter.addCondition(FieldKey.fromString("protocol/renewalDate"), new Date(), CompareType.DATE_LTE);
        TableSelector ts = new TableSelector(ti, filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" active projects associated with an expired IACUC protocol.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "ehr", "project", null, filter))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void duplicateAssignments(final Container c, User u, final HtmlStringBuilder msg)
    {
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("duplicateAssignments"));
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" animals double assigned to the same project.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "duplicateAssignments", null))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void duplicateCases(final Container c, User u, final HtmlStringBuilder msg)
    {
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("duplicateCases"));
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" animals with multiple active cases of the same category. One of the duplicates should be closed or set for review</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "duplicateCases", null))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }


    protected void protocolsWithFutureApproveDates(final Container c, User u, final HtmlStringBuilder msg)
    {
        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        cal.add(Calendar.DATE, 7);
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("approve"), cal.getTime(), CompareType.DATE_GTE);
        TableSelector ts = new TableSelector(getEHRSchema(c, u).getTable("protocol"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" IACUC protocols with approve dates listed more than 7 days in the future.</b><br>");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "ehr", "protocol", null).addParameter("query.approve~dategte", "+7d"))).append("\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    /**
     * we find assignments with projected releases tomorrow
     * Kollil, 2/12/2023: This warning is removed as per Tkt #9095 request
     */
    protected void assignmentsProjectedTomorrow(final Container c, User u, final HtmlStringBuilder msg)
    {
        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        cal.add(Calendar.DATE, 1);

        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("isActive"), true, CompareType.EQUAL);
        filter.addCondition(FieldKey.fromString("projectedRelease"), cal.getTime(), CompareType.DATE_EQUAL);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("Assignment"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>ALERT: There are ").append(count).unsafeAppend(" assignments with a projected release date for tomorrow.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "Assignment", null).addParameter("query.projectedRelease~dateeq", getDateFormat(c).format(cal.getTime())))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    /**
     * we find assignments with projected releases today
     * Kollil, 2/12/2023: This warning is removed as per Tkt #9095 request
     */
    protected void assignmentsProjectedToday(final Container c, User u, final HtmlStringBuilder msg)
    {
        Date date = new Date();
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("projectedRelease"), date, CompareType.DATE_LTE);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("Assignment"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>ALERT: There are ").append(count).unsafeAppend(" assignments with a projected release date for today or earlier that have not already been ended.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "Assignment", null).addParameter("query.projectedRelease~datelte", getDateFormat(c).format(date)))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    /**
     * protocols with active animals that expire in next 30 days
     */
    //TODO GH Issue 1575: depends on ehr.protocol daysUntilRenewal, which has no PostgreSQL equivalent, so this never runs.
    protected void protocolsWithAnimalsExpiringSoon(final Container c, User u, final HtmlStringBuilder msg)
    {
        if (!DbScope.getLabKeyScope().getSqlDialect().isSqlServer())
        {
            return;
        }

        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("daysUntilRenewal"), 30, CompareType.LTE);
        filter.addCondition(FieldKey.fromString("activeAnimals/totalActiveAnimals"), 0, CompareType.GT);

        TableInfo ti = getEHRSchema(c, u).getTable("protocol");

        List<FieldKey> colKeys = new ArrayList<>();
        colKeys.add(FieldKey.fromString("displayName"));
        colKeys.add(FieldKey.fromString("daysUntilrenewal"));
        colKeys.add(FieldKey.fromString("activeAnimals/totalActiveAnimals"));
        final Map<FieldKey, ColumnInfo> columns = QueryService.get().getColumns(ti, colKeys);

        TableSelector ts = new TableSelector(ti, columns.values(), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" protocols with active assignments set to expire within the next 30 days.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "ehr", "protocol", null).addParameter("query.daysUntilRenewal~lte", "30").addParameter("query.activeAnimals/totalActiveAnimals~gt", "0"))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    /**
     * we find death records without a corresponding demographics record
     */
    protected void deathRecordsWithoutDemographics(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/Dataset/Demographics/Id"), null, CompareType.ISBLANK);
        filter.addCondition(FieldKey.fromString("notAtCenter"), true, CompareType.NEQ_OR_NULL);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("Deaths"), filter, new Sort(getStudy(c).getSubjectColumnName()));
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" death records without a corresponding demographics record.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "Deaths", null).addParameter("query.Id/Dataset/Demographics/Id~isblank", "").addParameter("query.notAtCenter~neqornull", "true"))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    /**
     * we find birth records without a corresponding demographics record
     */
    protected void birthRecordsWithoutDemographics(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/Dataset/Demographics/Id"), null, CompareType.ISBLANK);
        filter.addCondition(FieldKey.fromString("qcstate/PublicData"), true, CompareType.EQUAL);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("Birth"), Collections.singleton(getStudy(c).getSubjectColumnName()), filter, new Sort(getStudy(c).getSubjectColumnName()));
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" finalized birth records without a corresponding demographics record.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "Birth", null).addParameter("query.Id/Dataset/Demographics/Id~isblank", ""))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void pedigreeIssues(final Container c, User u, final HtmlStringBuilder msg)
    {
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("parentsYoungerThanOffspring"), Collections.singleton(getStudy(c).getSubjectColumnName()));
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" parentage records where the parent is younger than the offspring.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "parentsYoungerThanOffspring", null))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }

        ts = new TableSelector(getStudySchema(c, u).getTable("parentsWrongGenderOrSpecies"), Collections.singleton(getStudy(c).getSubjectColumnName()));
        count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" parentage records listed with the wrong gender or species.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "parentsWrongGenderOrSpecies", null))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void incompleteBirthRecords(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(new SimpleFilter.OrClause(
                new CompareType.CompareClause(FieldKey.fromString("Id/demographics/gender"), CompareType.EQUAL, "p"),
                new CompareType.CompareClause(FieldKey.fromString("Id/demographics/gender"), CompareType.ISBLANK, null),
                new CompareType.CompareClause(FieldKey.fromString("Id/demographics/species"), CompareType.ISBLANK, null),
                new CompareType.CompareClause(FieldKey.fromString("Id/demographics/geographic_origin"), CompareType.ISBLANK, null)
        ));
        filter.addCondition(FieldKey.fromString("date"), "-30d", CompareType.DATE_GTE);
        filter.addCondition(FieldKey.fromString("qcstate/PublicData"), true, CompareType.EQUAL);

        TableInfo ti = getStudySchema(c, u).getTable("Birth");
        Set<FieldKey> keys = new HashSet<>();
        keys.add(FieldKey.fromString("Id"));
        keys.add(FieldKey.fromString("Id/demographics/gender/meaning"));
        keys.add(FieldKey.fromString("Id/demographics/species"));
        keys.add(FieldKey.fromString("Id/demographics/calculated_status"));
        keys.add(FieldKey.fromString("Id/demographics/geographic_origin"));

//        Modified: 2-20-2020 R. Blasa
        keys.add(FieldKey.fromString("date"));
        keys.add(FieldKey.fromString("remark"));


        final Map<FieldKey, ColumnInfo> cols = QueryService.get().getColumns(ti, keys);
        TableSelector ts = new TableSelector(ti, cols.values(), filter, new Sort(getStudy(c).getSubjectColumnName()));
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" finalized birth records within the past 30 days lacking information:</b><br><br>\n");
            final List<Renderable> rows = new ArrayList<>();
            ts.forEach(object -> {
                Results rs = new ResultsImpl(object, cols);
                ActionURL url = new ActionURL("ehr", "updateQuery", c)
                        .addParameter("schemaName", "study")
                        .addParameter("query.queryName", "demographics")
                        .addParameter("query.Id~eq", rs.getString("Id"));

                String status = rs.getString(FieldKey.fromString("Id/demographics/calculated_status"));
                //Added: 2-20-2020  R.Blasa
                Date birthDate = rs.getDate("date");
                //Added: 6-30-2026  R. Blasa
                String gender = rs.getString(FieldKey.fromString("Id/demographics/gender/meaning"));
                String species = rs.getString(FieldKey.fromString("Id/demographics/species"));
                String origin = rs.getString(FieldKey.fromString("Id/demographics/geographic_origin"));

                rows.add(TR(
                    TD(EmailLinks.link(rs.getString("Id"), url)),
                    TD(status == null ? "Unknown" : status),
                    TD(birthDate == null ? "Unknown" : birthDate.toString()),
                    TD(rs.getString("remark")),
                    TD(gender == null ? "MISSING" : gender),
                    TD(species == null ? "MISSING" : species),
                    TD(origin == null ? "MISSING" : origin)));
            });
            msg.append(TABLE(at(border, 1, style, TABLE_STYLE),
                TR(TD("Id"), TD("Status"), TD("Birth Date"), TD("Remarks"), TD("Gender"), TD("Species"), TD("Geographic Origin")),
                rows));
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    /**
     * we find protocols expiring soon.  this is based on protocols having a 3-year window
     */
    //TODO GH Issue 1575: depends on ehr.protocol daysUntilRenewal, which has no PostgreSQL equivalent. Also has no caller.
    protected void protocolsExpiringSoon(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("daysUntilRenewal"), 14, CompareType.DATE_LTE);
        TableSelector ts = new TableSelector(getEHRSchema(c, u).getTable("protocol"), Collections.singleton("protocol"), filter, new Sort("displayName"));
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" protocols that will expire within the next 14 days.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "ehr", "protocol", null).addParameter("query.daysUntilRenewal~lte", "14"))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    /**
     * Kollil : Find the pregnant NHPs whose gestation time is past 30 days
     */
    protected void checkPregnantGestation(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("thirty_days_pastGestation_date"), new Date(), CompareType.DATE_LTE);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("pregnancyGestationOverdue"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>Pregnant NHPs whose gestation time is past 30 days:</b><br>\n");
            msg.append("There are ").append(count).unsafeAppend(" pregnant animals 30 days past the gestation period.<br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "pregnancyGestationOverdue", null).addParameter("query.thirty_days_pastGestation_date~datelte", getDateTimeFormat(c).format(new Date())))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
        else
        {
            msg.unsafeAppend("<b>WARNING: There are no pregnant animals 30 days past the gestation period.</b><br>\n");
        }
    }

    /**
     * Kollil : Monkeys needing pregnancy checks
     * June 2023
     */
    protected void pregnancyChecks(final Container c, User u, final HtmlStringBuilder msg)
    {
        if (QueryService.get().getUserSchema(u, c, "study") == null) {
            msg.unsafeAppend("<b>Warning: The study schema has not been enabled in this folder, so the alert cannot run!<p><hr>");
            return;
        }
        //Pregnancy checks query
        TableInfo ti = QueryService.get().getUserSchema(u, c, "study").getTable("pregnancyChecks", ContainerFilter.Type.AllFolders.create(c, u));
        TableSelector ts = new TableSelector(ti, null, null);
        long count = ts.getRowCount();

        //Get num of rows
        if (count > 0) {
            msg.unsafeAppend("<b>Monkeys needing pregnancy checks:</b><br>\n");
            msg.append("There are ").append(count).unsafeAppend(" monkey(s) need pregnancy checks.<br>");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view the list of monkeys,", getExecuteQueryUrl(c, "study", "pregnancyChecks", null).addParameter("query.containerFilterName", "AllFolders"))).unsafeAppend("</p>\n");
            msg.unsafeAppend("<hr>");
        }
        else {
            msg.unsafeAppend("<b>WARNING: There are no monkeys that needs pregnancy checks! </b>");
            msg.unsafeAppend("<hr>");
        }

    }

    /**
     * Kollil, 5/12/2017 : Send DCM Notes notification on the action date
     * Modified by Kollil in Nov, 2021: Added animal Location to the alerts
     */
    protected void dcmNotesAlert(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("actiondate"), new Date(), CompareType.DATE_EQUAL);
        filter.addCondition(FieldKey.fromString("category"), "Notes Pertaining to DAR", CompareType.EQUAL);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("Notes_WithLocation"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" DCM action items.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "Notes_WithLocation", null).addParameter("query.actiondate~dateeq", getDateFormat(c).format(new Date())).addParameter("query.category~eq", "Notes Pertaining to DAR"))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("</p><br><hr>");
        }
        else
        {
            msg.unsafeAppend("<b>WARNING: There are no DCM action items!</b><br><hr>");
        }

        //Added by Kollil on 11/04/2020
        //New alert for DCM notes (category = notes pertaining to DAR) added the previous day.

        //Get yesterday date
        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        cal.add(Calendar.DATE, -1);
        String formatted = getDateFormat(c).format(cal.getTime());

        SimpleFilter filter1 = new SimpleFilter(FieldKey.fromString("date"), cal.getTime(), CompareType.DATE_EQUAL);
        filter1.addCondition(FieldKey.fromString("category"), "Notes Pertaining to DAR", CompareType.EQUAL);
        TableSelector ts1 = new TableSelector(getStudySchema(c, u).getTable("Notes_WithLocation"), filter1, null);
        long count1 = ts1.getRowCount();
        if (count1 > 0)
        {
            msg.unsafeAppend("<b>There are ").append(count1).unsafeAppend(" DCM notes entries added yesterday where \"Category = Notes pertaining to DAR\". </b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "Notes_WithLocation", null).addParameter("query.date~dateeq", formatted).addParameter("query.category~eq", "Notes Pertaining to DAR"))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("</p><br><hr>\n\n");
        }
        else
        {
            msg.unsafeAppend("<b>WARNING: No DCM notes added yesterday where \"Category = Notes pertaining to DAR\"!</b><br><hr>");
        }

        //Added by Kollil on 11/04/2020
        //New alert for Flags added the previous day.
        SimpleFilter filter2 = new SimpleFilter(FieldKey.fromString("date"), cal.getTime(), CompareType.DATE_EQUAL);
        TableSelector ts2 = new TableSelector(getStudySchema(c, u).getTable("Flags_WithLocation"), filter2, null);
        long count2 = ts2.getRowCount();
        if (count2 > 0)
        {
            msg.unsafeAppend("<b>There are ").append(count2).unsafeAppend(" flags added yesterday. </b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "Flags_WithLocation", null).addParameter("query.date~dateeq", formatted))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("</p><hr>");
        }
        else
        {
            msg.unsafeAppend("<b>WARNING: There are no flags added yesterday!</b><br><hr>");
        }
    }

    /**
     * Kollil, 5/12/2017 : Send BSU Notes notification on the action date
     */
    protected void bsuNotesAlert(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("actiondate"), new Date(), CompareType.DATE_EQUAL);
        filter.addCondition(FieldKey.fromString("category"), "BSU Notes", CompareType.EQUAL);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("notes"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" BSU action items.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "notes", null).addParameter("query.actiondate~dateeq", getDateTimeFormat(c).format(new Date())).addParameter("query.category~eq", "BSU Notes"))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
        else
        {
            msg.unsafeAppend("<b>WARNING: There are no BSU action items!</b><br>\n");
        }
    }

    /* Created by Kollil on Nov 1st, 2021
    Create an alert to show the following fasts treatments prescribed on the current day between 16:00 - 7:30Am
    1. Complete NPO - 2440
    2. Overnight Fast - 1807
    3. AM Fast - 1804

    Changes made by Kolli on Mar 8th, 2022
    Carly requested the following changes
    1. I can remove the "Performed by" for all the alerts.
    2. Is there an option to show who requested it and their contact information? - Yes, I can add that
    3. Can we remove the column of charge unit in the alert as well? - Yes, I will remove the chargeunit field.
    4. Added First contact, Second contact, Third Contact and Created, Created By annd Lab Phone num from ehr.requests table
    */
    protected void processFastsTreatments(final Container c, User u, final HtmlStringBuilder msg)
    {
        if (QueryService.get().getUserSchema(u, c, "study") == null) {
            msg.unsafeAppend("<b>Warning: The study schema has not been enabled in this folder, so the alert cannot run!<p><hr>");
            return;
        }
        //Fasts query
        TableInfo ti = QueryService.get().getUserSchema(u, c, "study").getTable("TreatmentSchedulePostOpFasts", ContainerFilter.Type.AllFolders.create(c, u));
        //((ContainerFilterable) ti).setContainerFilter(ContainerFilter.Type.AllFolders.create(c, u));
        TableSelector ts = new TableSelector(ti, null, null);
        long count = ts.getRowCount();

        //Get num of rows
        if (count > 0) {
            msg.unsafeAppend("<b>").append(count).unsafeAppend(" Fast treatment(s) scheduled for today:</b>");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view the fast treatments in PRIME", getExecuteQueryUrl(c, "study", "TreatmentSchedulePostOpFasts", null).addParameter("query.containerFilterName", "AllFolders"))).unsafeAppend("</p>\n");
            msg.unsafeAppend("<hr>");
        }
        else {
            msg.unsafeAppend("<b> There are no Fast treatments scheduled today! </b>");
            msg.unsafeAppend("<hr>");
        }

        //Display the daily report in the email
        if (count > 0)
        {
            Set<FieldKey> columns = new HashSet<>();
            columns.add(FieldKey.fromString("Id"));
            columns.add(FieldKey.fromString("location"));
            columns.add(FieldKey.fromString("date"));
            columns.add(FieldKey.fromString("enddate"));
            columns.add(FieldKey.fromString("project"));
            columns.add(FieldKey.fromString("procedurename"));
            columns.add(FieldKey.fromString("instructions"));
            columns.add(FieldKey.fromString("remark"));
            columns.add(FieldKey.fromString("FirstContact"));
            columns.add(FieldKey.fromString("SecondContact"));
            columns.add(FieldKey.fromString("ThirdContact"));
            columns.add(FieldKey.fromString("createdby"));
            columns.add(FieldKey.fromString("created"));
            columns.add(FieldKey.fromString("LabPhoneNum"));
            columns.add(FieldKey.fromString("status"));

            final Map<FieldKey, ColumnInfo> colMap = QueryService.get().getColumns(ti, columns);
            TableSelector ts2 = new TableSelector(ti, colMap.values(), null, null);

            msg.unsafeAppend("<hr><b>Today's Fast Treatments:</b><br><br>\n");
            final List<Renderable> rows = new ArrayList<>();
            ts2.forEach(object -> {
                Results rs = new ResultsImpl(object, colMap);
                ActionURL url = getParticipantURL(c, rs.getString("Id"));

                rows.add(TR(at(bgcolor, "#FFFACD"), TD(B(EmailLinks.link(rs.getString("Id"), url))),
                    textCells(rs, "location", "date", "enddate", "project", "procedurename", "instructions", "remark", "FirstContact", "SecondContact", "ThirdContact", "createdby", "created", "LabPhoneNum", "status")));
            });

            msg.append(colorHeaderTable("#FFD700", List.of("Id", "Location", "Start Date", "End Date", "Project", "Procedure", "Instructions", "Remark", "First Contact", "Second Contact", "Third Contact", "Created By", "Created", "Lab Phone Num", "Status"), rows));
        }

    }    //End of Fasts alert

    
    /**
     * Kollil, 10/24/2019 : PMIC scheduler alert notifications Daily & Weekly
     */
    protected void pmicSchedulerAlert(final Container c, User u, final HtmlStringBuilder msg)
    {
        //PMIC container: 783D2EA5-C6AC-1036-A33C-BD25D0574070
        if (QueryService.get().getUserSchema(u, c, "extscheduler") == null) {
            msg.unsafeAppend("<b>Warning: The extscheduler schema has not been enabled in this folder, so the alert cannot run!<p><hr>");
            return;
        }
        //Daily events query
        TableInfo ti = QueryService.get().getUserSchema(u, c, "extscheduler").getTable("PMIC_Scheduler_Daily", ContainerFilter.Type.AllFolders.create(c, u));
        //((ContainerFilterable) ti).setContainerFilter(ContainerFilter.Type.AllFolders.create(c, u));
        TableSelector ts = new TableSelector(ti, null, null);
        long count = ts.getRowCount();

        //Weekly events query
        TableInfo ti1 = QueryService.get().getUserSchema(u, c, "extscheduler").getTable("PMIC_Scheduler_Weekly", ContainerFilter.Type.AllFolders.create(c, u));
        //((ContainerFilterable) ti1).setContainerFilter(ContainerFilter.Type.AllFolders.create(c, u));
        TableSelector ts1 = new TableSelector(ti1, null, null);
        long count1 = ts1.getRowCount();

        //Daily events count
        if (count > 0) {
            msg.unsafeAppend("<b>").append(count).unsafeAppend(" PMIC event(s) scheduled for today:</b>");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view the events in PRIME", getExecuteQueryUrl(c, "extscheduler", "PMIC_Scheduler_Daily", null).addParameter("query.containerFilterName", "AllFolders"))).unsafeAppend("</p>\n");
            msg.unsafeAppend("<hr>");
        }
        else {
            msg.unsafeAppend("<b> There are no PMIC events scheduled today! </b>");
            msg.unsafeAppend("<hr>");
        }

        //Weekly events count
        if (count1 > 0) {
            msg.unsafeAppend("<b>").append(count1).unsafeAppend(" PMIC event(s) scheduled this week:</b>");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view the events in PRIME", getExecuteQueryUrl(c, "extscheduler", "PMIC_Scheduler_Weekly", null).addParameter("query.containerFilterName", "AllFolders"))).unsafeAppend("</p>\n");
            msg.unsafeAppend("<hr>");
        }
        else {
            msg.unsafeAppend("<b> There are no PMIC events scheduled this week! </b>");
            msg.unsafeAppend("<hr>");
        }

        //Display the daily report in the email
        if (count > 0)
        {
            Set<FieldKey> columns = new HashSet<>();
            columns.add(FieldKey.fromString("resourceid"));
            columns.add(FieldKey.fromString("startdate"));
            columns.add(FieldKey.fromString("enddate"));
            columns.add(FieldKey.fromString("name"));
            columns.add(FieldKey.fromString("alias"));
            columns.add(FieldKey.fromString("quantity"));
            columns.add(FieldKey.fromString("comments"));
            columns.add(FieldKey.fromString("color"));
            columns.add(FieldKey.fromString("room"));
            columns.add(FieldKey.fromString("bldg"));

            final Map<FieldKey, ColumnInfo> colMap = QueryService.get().getColumns(ti, columns);
            TableSelector ts2 = new TableSelector(ti, colMap.values(), null, null);

            msg.unsafeAppend("<hr><b>Today's PMIC events:</b><br><br>\n");
            final List<Renderable> rows = new ArrayList<>();
            ts2.forEach(object -> {
                Results rs = new ResultsImpl(object, colMap);
                rows.add(TR(at(bgcolor, "#FFFACD"), textCells(rs, "resourceid", "startdate", "enddate", "name", "alias", "quantity", "comments", "color", "room", "bldg")));
            });

            msg.append(colorHeaderTable("#FFD700", List.of("Resource Id", "Start Date", "End Date", "Name", "Alias", "Quantity", "Comments", "Color", "Room", "Bldg"), rows));
        }

        //Display the weekly report in the email
        if (count1 > 0) {
            Set<FieldKey> columns1 = new HashSet<>();
            columns1.add(FieldKey.fromString("resourceid"));
            columns1.add(FieldKey.fromString("startdate"));
            columns1.add(FieldKey.fromString("enddate"));
            columns1.add(FieldKey.fromString("name"));
            columns1.add(FieldKey.fromString("alias"));
            columns1.add(FieldKey.fromString("quantity"));
            columns1.add(FieldKey.fromString("comments"));
            columns1.add(FieldKey.fromString("color"));
            columns1.add(FieldKey.fromString("room"));
            columns1.add(FieldKey.fromString("bldg"));

            final Map<FieldKey, ColumnInfo> colMap1 = QueryService.get().getColumns(ti1, columns1);
            TableSelector ts3 = new TableSelector(ti1, colMap1.values(), null, null);

            msg.unsafeAppend("<br><b>Weekly PMIC events:</b><br><br>\n");
            final List<Renderable> rows = new ArrayList<>();
            ts3.forEach(object -> {
                Results rs1 = new ResultsImpl(object, colMap1);
                rows.add(TR(at(bgcolor, "#CEF6CE"), textCells(rs1, "resourceid", "startdate", "enddate", "name", "alias", "quantity", "comments", "color", "room", "bldg")));
            });

            msg.append(colorHeaderTable("#00FF7F", List.of("Resource Id", "Start Date", "End Date", "Name", "Alias", "Quantity", "Comments", "Color", "Room", "Bldg"), rows));
        }

    }
    //End of PMIC alert

    /**
     * Kollil, 03/24/2021 : PMIC services request alert
     */
    protected void pmicServicesRequestAlert(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("date"), new Date(), CompareType.DATE_GTE);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("PMIC_ServicesRequestAlert"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>").append(count).unsafeAppend(" PMIC procedures found.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "PMIC_ServicesRequestAlert", null))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("</p><br><hr>");
        }
        else
        {
            msg.unsafeAppend("<b>WARNING: There are no scheduled PMIC procedures!</b><br><hr>");
        }
    }
    //End of PMIC alert

    /**
     * Kollil, 12/22/2022 : Find the procedure entries in the encounters table where the PainCategory on the procedure is not defined (IS NULL).
     * This email notification is sent to Jeff every Thursday at 7:30am.
     */
    protected void proceduresWithoutUSDAPainLevels(final Container c, User u, final HtmlStringBuilder msg)
    {
        if (QueryService.get().getUserSchema(u, c, "onprc_ehr") == null) {
            msg.unsafeAppend("<b>Warning: The onprc_ehr schema has not been enabled in this folder, so the alert cannot run!<p><hr>");
            return;
        }

        //procedures query
        TableInfo ti = QueryService.get().getUserSchema(u, c, "onprc_ehr").getTable("Procedures_Missing_PainLevels", ContainerFilter.Type.AllFolders.create(c, u));
        //((ContainerFilterable) ti).setContainerFilter(ContainerFilter.Type.AllFolders.create(c, u));
        TableSelector ts = new TableSelector(ti, null, null);
        long count = ts.getRowCount();

        if (count > 0) {//procedures count
            msg.unsafeAppend("<br><b>The following procedures were performed with missing USDA pain categories:</b><br><br>");
            msg.unsafeAppend("<b>").append(count).unsafeAppend(" procedure(s) found:</b>");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view the procedures in PRIME", getExecuteQueryUrl(c, "onprc_ehr", "Procedures_Missing_PainLevels", null))).unsafeAppend("</p>\n");
            msg.unsafeAppend("<hr>");
        }

        if (count == 0) {
            msg.unsafeAppend("<b>Currently, there are no active procedures with missing USDA categories!</b><hr>");
        }

        //Display the daily report in the email
        if (count > 0)
        {
            Set<FieldKey> columns = new HashSet<>();
            columns.add(FieldKey.fromString("Id"));
            columns.add(FieldKey.fromString("project"));
            columns.add(FieldKey.fromString("date"));
            columns.add(FieldKey.fromString("name"));
            columns.add(FieldKey.fromString("PainCategories"));

            final Map<FieldKey, ColumnInfo> colMap = QueryService.get().getColumns(ti, columns);
            TableSelector ts2 = new TableSelector(ti, colMap.values(), null, null);

            final List<Renderable> rows = new ArrayList<>();
            ts2.forEach(new Selector.ForEachBlock<>()
            {
                @Override
                public void exec(ResultSet object) throws SQLException
                {
                    Results rs = new ResultsImpl(object, colMap);
                    rows.add(TR(textCells(rs, "Id", "project", "date", "name", "PainCategories")));
                }
            });

            msg.append(colorHeaderTable("#00FF7F", List.of("Id", "Center Project", "Date", "Procedure", "USDA Categories"), rows)).unsafeAppend("<br>");
        }
    }

    /**
     * Kollil, 2/12/2024 : Find the procedure entries where the PainCategory is not defined (IS NULL).
     * This email notification is sent to Jeff every Thursday at 7:30am.
     */
    protected void proceduresCreatedWithNoPainLevels(final Container c, User u, final HtmlStringBuilder msg)
    {
        if (QueryService.get().getUserSchema(u, c, "onprc_ehr") == null) {
            msg.unsafeAppend("<b>Warning: The onprc_ehr schema has not been enabled in this folder, so the alert cannot run!<p><hr>");
            return;
        }

        //procedures query
        TableInfo ti = QueryService.get().getUserSchema(u, c, "onprc_ehr").getTable("NewProcedures_missing_PainLevels", ContainerFilter.Type.AllFolders.create(c, u));
        //((ContainerFilterable) ti).setContainerFilter(ContainerFilter.Type.AllFolders.create(c, u));
        TableSelector ts = new TableSelector(ti, null, null);
        long count = ts.getRowCount();

        if (count > 0) {//procedures count
            msg.unsafeAppend("<br><b>Procedures created with no USDA pain categories:</b><br><br>");
            msg.unsafeAppend("<b>").append(count).unsafeAppend(" procedure(s) found:</b>");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view the procedures in PRIME", getExecuteQueryUrl(c, "onprc_ehr", "NewProcedures_missing_PainLevels", null))).unsafeAppend("</p>\n");
            msg.unsafeAppend("<hr>");
        }

        if (count == 0) {
            msg.unsafeAppend("<b>Currently, there are no active procedures with no USDA pain categories!</b><hr>");
        }

        //Display the daily report in the email
        if (count > 0)
        {
            Set<FieldKey> columns = new HashSet<>();
            columns.add(FieldKey.fromString("ProcedureName"));
            columns.add(FieldKey.fromString("USDAPainCategories"));
            columns.add(FieldKey.fromString("Category"));
            columns.add(FieldKey.fromString("IsMajor"));
            columns.add(FieldKey.fromString("Active"));

            final Map<FieldKey, ColumnInfo> colMap = QueryService.get().getColumns(ti, columns);
            TableSelector ts2 = new TableSelector(ti, colMap.values(), null, null);

            final List<Renderable> rows = new ArrayList<>();
            ts2.forEach(new Selector.ForEachBlock<>()
            {
                @Override
                public void exec(ResultSet object) throws SQLException
                {
                    Results rs = new ResultsImpl(object, colMap);
                    rows.add(TR(textCells(rs, "ProcedureName", "USDAPainCategories", "Category")));
                }
            });

            msg.append(colorHeaderTable("#00FF7F", List.of("Procedure Name", "USDA Pain Categories", "Category"), rows));
        }
    }
    //End of USDA Pain levels alert

    /**
     * Kollil, 03/18/2021 : Housing transfer notifications Daily
     */
    protected void housingTransferAlert(final Container c, User u, final HtmlStringBuilder msg)
    {
        if (QueryService.get().getUserSchema(u, c, "onprc_ehr") == null) {
            msg.unsafeAppend("<b>Warning: The onprc_ehr schema has not been enabled in this folder, so the alert cannot run!<p><hr>");
            return;
        }

        //Daily transfers query
        TableInfo ti = QueryService.get().getUserSchema(u, c, "onprc_ehr").getTable("housing_transfers", ContainerFilter.Type.AllFolders.create(c, u));
        //((ContainerFilterable) ti).setContainerFilter(ContainerFilter.Type.AllFolders.create(c, u));
        TableSelector ts = new TableSelector(ti, null, new Sort("building,area,room,cage")); //Added the sort parameters by Kollil, 4/16/2024
        long count = ts.getRowCount();

        if (count > 0) {//transfers count
            msg.unsafeAppend("<br><b>Housing Transfers:</b><br><br>");
            msg.unsafeAppend("<b>").append(count).unsafeAppend(" animal transfers were found in last 24 hours:</b>");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view the transfers in PRIME", getExecuteQueryUrl(c, "onprc_ehr", "housing_transfers", null))).unsafeAppend("</p>\n");
            msg.unsafeAppend("<hr>");
        }
        if (count == 0) {
            msg.unsafeAppend("<b>There are no animal transfers today!</b><hr>");
        }

        //Display the daily report in the email
        if (count > 0) {
            Set<FieldKey> columns = new HashSet<>();
            columns.add(FieldKey.fromString("Id"));
            columns.add(FieldKey.fromString("Indate"));
            columns.add(FieldKey.fromString("Building"));
            columns.add(FieldKey.fromString("Area"));
            columns.add(FieldKey.fromString("Room"));
            columns.add(FieldKey.fromString("Cage"));
            columns.add(FieldKey.fromString("housingType"));
            columns.add(FieldKey.fromString("housingCondition"));
            columns.add(FieldKey.fromString("ReasonForMove"));
            columns.add(FieldKey.fromString("Remark"));
            columns.add(FieldKey.fromString("TotalAnimals"));
            columns.add(FieldKey.fromString("ActiveClinicalTreatment"));
            columns.add(FieldKey.fromString("ActiveDiets"));

            final Map<FieldKey, ColumnInfo> colMap = QueryService.get().getColumns(ti, columns);
            TableSelector ts2 = new TableSelector(ti, colMap.values(), null, new Sort("building,area,room,cage")); //Added the sort parameters by Kollil, 4/16/2024

            //Legend
            msg.append(TABLE(at(border, 1, style, TABLE_STYLE),
                TR(TD(B("LEGEND:"))),
                TR(at(bgcolor, "#FFFF00"), TD(B("Yellow row indicates animal transferred into an empty room."))),
                TR(at(bgcolor, "#00FFFF"), TD(B("Blue cell indicates animal has active Clinical treatments with no Diets."))),
                TR(at(bgcolor, "#FFA500"), TD(B("Orange cell indicates animal has active Clinical treatments including Diets (or) just Diets.")))));
            msg.unsafeAppend("<br><br>");

            final List<Renderable> rows = new ArrayList<>();
            ts2.forEach(object -> {
                Results rs = new ResultsImpl(object, colMap);
                ActionURL url = getParticipantURL(c, rs.getString("Id"));
                int animal_count = rs.getInt("TotalAnimals");

                Renderable idCell;
                if (rs.getString("ActiveClinicalTreatment") != null && rs.getString("ActiveDiets") == null)
                {  //High light with blue color if there are any active treatments
                    idCell = TD(at(style, "background-color:#00FFFF"), EmailLinks.link(rs.getString("Id"), url));
                }
                else if (rs.getString("ActiveClinicalTreatment") != null && rs.getString("ActiveDiets") != null)
                { //High light with orange color if there are any diets within treatments
                    idCell = TD(at(style, "background-color:#FFA500"), EmailLinks.link(rs.getString("Id"), url));
                }
                else
                {
                    idCell = TD(EmailLinks.link(rs.getString("Id"), url));
                }

                List<Renderable> cells = textCells(rs, "InDate", "Building", "Area", "Room", "Cage", "housingType", "housingCondition", "ReasonForMove", "Remark");
                if (animal_count == 0)
                { //high light the row in yellow if the room was empty before the move
                    rows.add(TR(at(bgcolor, "#FFFF00"), idCell, cells, TD(animal_count)));
                }
                else
                { //animal moving into non-empty room
                    rows.add(TR(idCell, cells, TD(animal_count)));
                }
            });

            msg.append(colorHeaderTable("#00FF7F", List.of("Id", "In Date", "Building", "Area", "Room", "Cage", "Housing Type", "Housing Condition", "Reason For Move", "Remark", "Num animals before the transfer"), rows));
        }
    }
    //End of housing transfer alert

    /**
     * Kollil, 06/27/2024 : Long-term clinical meds notifications Daily
     * Refer Tkt# 10897 for more details
     */
    protected void LongTermMedsAlert(final Container c, User u, final HtmlStringBuilder msg)
    {
        if (QueryService.get().getUserSchema(u, c, "onprc_ehr") == null) {
            msg.unsafeAppend("<b>Warning: The onprc_ehr schema has not been enabled in this folder, so the alert cannot run!<p><hr>");
            return;
        }

        //Daily meds query
        TableInfo ti = QueryService.get().getUserSchema(u, c, "onprc_ehr").getTable("SoonExpiringLongTermMeds", ContainerFilter.Type.AllFolders.create(c, u));
        TableSelector ts = new TableSelector(ti, null, new Sort("AssignedVet, Room"));
        long count = ts.getRowCount();
        if (count == 0) {
            msg.unsafeAppend("<b>There are no long-term clinical meds expiring soon!</b><hr>");
        }
        else if (count > 0)
        {
            //Display the report link on the notification page
            msg.unsafeAppend("<br><b>Soon Expiring Long-Term Clinical Meds:</b><br><br>");
            msg.unsafeAppend("<b>").append(count).unsafeAppend(" soon to be expiring long-term clinical meds were found:</b>");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view the meds", getExecuteQueryUrl(c, "onprc_ehr", "SoonExpiringLongTermMeds", null))).unsafeAppend("</p>\n");
            msg.unsafeAppend("<hr>");

            //Display the report in the email
            Set<FieldKey> columns = new HashSet<>();
            columns.add(FieldKey.fromString("Id"));
            columns.add(FieldKey.fromString("date"));
            columns.add(FieldKey.fromString("enddate"));
            columns.add(FieldKey.fromString("AssignedVet"));
            columns.add(FieldKey.fromString("Room"));
            columns.add(FieldKey.fromString("frequency"));
            columns.add(FieldKey.fromString("treatmentTimes"));
            columns.add(FieldKey.fromString("Treatment"));
            columns.add(FieldKey.fromString("volume"));
            columns.add(FieldKey.fromString("concentration"));
            columns.add(FieldKey.fromString("amount"));
            columns.add(FieldKey.fromString("route"));
            columns.add(FieldKey.fromString("remark"));

            final Map<FieldKey, ColumnInfo> colMap = QueryService.get().getColumns(ti, columns);
            TableSelector ts2 = new TableSelector(ti, colMap.values(), null, new Sort("AssignedVet, Room"));

            final List<Renderable> rows = new ArrayList<>();
            ts2.forEach(object -> {
                Results rs = new ResultsImpl(object, colMap);
                ActionURL url = getParticipantURL(c, rs.getString("Id"));

                rows.add(TR(TD(EmailLinks.link(rs.getString("Id"), url)),
                    textCells(rs, "date", "enddate", "AssignedVet", "Room", "frequency", "treatmentTimes", "Treatment", "volume", "concentration", "amount", "route", "remark")));
            });

            msg.unsafeAppend("<br>");
            msg.append(colorHeaderTable("#00FF7F", List.of("Id", "Begin Date", "End Date", "Assigned Vet", "Room", "Frequency", "Times", "Treatment", "Volume", "Drug Conc", "Amount", "Route", "Remark"), rows));
        }
    }
    //End of Long term meds alert

    /**
     * we find protocols over the animal limit
     * Kollil, 2/12/2023: This warning is removed as per Tkt #9095 request
     */
    protected void protocolsOverLimit(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("totalRemaining"), 0, CompareType.LT);
        filter.addCondition(FieldKey.fromString("isActive"), true);
        TableSelector ts = new TableSelector(getEHRSchema(c, u).getTable("animalUsage"), filter, new Sort(getStudy(c).getSubjectColumnName()));
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" protocols that have exceeded the allowable animal limit, based on the data in the system.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "ehr", "animalUsage", null).addParameter("query.totalRemaining~lt", "0").addParameter("query.isActive~eq", "true"))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    /**
     * we find protocols nearing the animal limit, based on number and percent
     * Kollil, 2/12/2023: This warning is removed as per Tkt #9095 request
     */
    protected void assignmentsNotAllowed(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("project/protocol/enddateCoalesced"), new Date(), CompareType.DATE_GTE);
        filter.addCondition(FieldKey.fromString("date"), "-3y", CompareType.DATE_GTE);

        TableSelector ts = new TableSelector(getEHRSchema(c, u).getTable("assignmentsNotAllowed"), filter, new Sort(getStudy(c).getSubjectColumnName()));
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" assignments to active IACUC Protocols within the past 3 years that do not match known allowable animal counts (for example, animals assigned prior to the start or end of the dates listed, or cynos assigned to a project only approved for rhesus).</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "ehr", "assignmentsNotAllowed", null).addParameter("query.project/protocol/enddateCoalesced~dategte", "-0d").addParameter("query.date~dategte", "-3y"))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    //Added: 8-7-2018  R.Blasa
    //Modified: 2/4/2022 Kollil, Tkt #7928
    protected void ValidateBiirthHousingHistory(final Container c, User u, final HtmlStringBuilder msg)
    {
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("BirthInitialHousingMismatch"), null, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" Birth Id(s) found with mismatched initial locations.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "BirthInitialHousingMismatch", null))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
        // Changed: 2/4/2022, by Kolli. Tkt #7928. Commented out this part of the code so it doesn't send the alert if there are no discrepancies.
//        else
//        {
//            msg.append("<b>WARNING: There are no Birth Initial Housing mismtached locations to report.</b><br>\n");
//        }
    }


    protected void overlappingProtocolCounts(final Container c, User u, final HtmlStringBuilder msg)
    {
        TableSelector ts = new TableSelector(getEHRSchema(c, u).getTable("protocolGroupsOverlapping"));
        Map<String, List<Aggregate.Result>> results = ts.getAggregates(Arrays.asList(new Aggregate(FieldKey.fromString("protocol"), Aggregate.BaseType.COUNT, null, true), new Aggregate(FieldKey.fromString("project"), Aggregate.BaseType.COUNT, null, true)));
        Long totalProtocol = (Long)(results.get("protocol").getFirst().getValue());
        Long totalProject = (Long)(results.get("project").getFirst().getValue());

        if (totalProject > 0 || totalProtocol > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(Math.max(totalProject, totalProtocol)).unsafeAppend(" IACUC Protocols or Center Projects that list allowable animal groups that overlap or conflict.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "ehr", "protocolGroupsOverlapping", null))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void getGeographicOriginConflicts(final Container c, User u, final HtmlStringBuilder msg)
    {
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("geographicOriginConflicts"));
        long count = ts.getRowCount();

        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" animals where the demographics table value for geographic origin conflicts with genetic ancestry.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "geographicOriginConflicts", null))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    /**
     * we find all animals that died in the past 90 days where there isnt a weight within 7 days of death:
     */
    protected void deathWeightCheck(final Container c, User u, final HtmlStringBuilder msg)
    {
        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        cal.add(Calendar.DATE, -90);

        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("death"), cal.getTime(), CompareType.DATE_GTE);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("validateFinalWeights"), filter, new Sort(getStudy(c).getSubjectColumnName()));
        long total = ts.getRowCount();

        if (total > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(total).unsafeAppend(" animals that are dead, but do not have a weight within the previous 7 days:</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "validateFinalWeights", null).addParameter("query.death~dategte", "-90d"))).unsafeAppend("</p>\n");
            msg.unsafeAppend("<hr>\n");
        }
    }

    /**
     * we find demographics records in the past 90 days missing a gender
     */
    protected void demographicsWithoutGender(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("gender/meaning"), PageFlowUtil.set("", "Unknown"), CompareType.IN);
        filter.addCondition(FieldKey.fromString("calculated_status"), "Alive", CompareType.EQUAL);
        filter.addCondition(FieldKey.fromString("Id/age/ageInDays"), 30, CompareType.GTE);

        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("Demographics"), filter, new Sort(getStudy(c).getSubjectColumnName()));
        if (ts.getRowCount() > 0)
        {
            msg.unsafeAppend("<b>WARNING: The following animals are listed as Alive and are over 30 days old, but do not have a known gender:</b><br>\n");
            ts.forEach(rs -> {
                msg.append(rs.getString(getStudy(c).getSubjectColumnName()));
                if (rs.getDate("birth") == null)
                    msg.append(" (").append(getDateFormat(c).format(rs.getDate("birth"))).append(")");

                msg.unsafeAppend("<br>\n");
            });
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view these animals", getExecuteQueryUrl(c, "study", "Demographics", null).addParameter("query.gender/meaning~in", ";Unknown").addParameter("query.calculated_status~eq", "Alive").addParameter("query.Id/age/ageInDays~gte", "30"))).unsafeAppend("</p>\n");
            msg.unsafeAppend("<hr>\n");
        }
    }

    /**
     * we find birth records in the past 90 days missing a gender
     */
    protected void birthWithoutGender(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("date"), "-90d", CompareType.DATE_GTE);
        filter.addCondition(FieldKey.fromString("gender"), null, CompareType.ISBLANK);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("Birth"), filter, new Sort(getStudy(c).getSubjectColumnName()));
        if (ts.getRowCount() > 0)
        {
            msg.unsafeAppend("<b>WARNING: The following birth records were entered in the last 90 days, but are missing a gender:</b><br>\n");
            ts.forEach(rs -> msg.append(rs.getString(getStudy(c).getSubjectColumnName())).append(" (").append(getDateFormat(c).format(rs.getDate("date"))).unsafeAppend(")<br>\n"));

            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view these animals", getExecuteQueryUrl(c, "study", "Birth", null).addParameter("query.gender~isblank", "").addParameter("query.date~dategte", "-90d"))).unsafeAppend("</p>\n");
            msg.unsafeAppend("<hr>\n");
        }
    }

    /**
     * we find non-continguous housing records
     */
    protected void nonContiguousHousing(final Container c, User u, final HtmlStringBuilder msg)
    {
        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        cal.add(Calendar.YEAR, -1);

        UserSchema us = getStudySchema(c, u);
        QueryDefinition qd = us.getQueryDefForTable("HousingCheck");
        List<QueryException> errors = new ArrayList<>();
        TableInfo ti = qd.getTable(us, errors, true);
        if (null == ti)
            return;

        SQLFragment sql = ti.getFromSQL("hc");
        Map<String, Object> params = new HashMap<>();
        params.put("MINDATE", cal.getTime());
        sql = new SQLFragment("SELECT * FROM ").append(sql);
        QueryService.get().bindNamedParameters(sql, params);

        SqlSelector ss = new SqlSelector(ti.getSchema(), sql);
        long total = ss.getRowCount();

        if (total > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(total).append(" housing records since ").append(getDateFormat(c).format(cal.getTime())).unsafeAppend(" that do not have a contiguous previous or next record.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "HousingCheck", null).addParameter("query.param.MINDATE", getDateFormat(c).format(cal.getTime())))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    /**
     * we find open-ended problems where the animal is not alive
     */
    protected void deadAnimalsWithActiveProblems(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/Dataset/Demographics/calculated_status"), "Alive", CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("isActive"), true, CompareType.EQUAL);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("Problem List"), filter, new Sort(getStudy(c).getSubjectColumnName()));
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" unresolved problems for animals not currently at the center.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "Problem List", null).addParameter("query.isActive~eq", "true").addParameter("query.Id/Dataset/Demographics/calculated_status~neqornull", "Alive"))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    /**
     * we find open ended treatments where the animal is not alive
     */
    protected void deadAnimalsWithActiveTreatments(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/Dataset/Demographics/calculated_status"), "Alive", CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("isActive"), true, CompareType.EQUAL);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("Treatment Orders"), filter, new Sort(getStudy(c).getSubjectColumnName()));
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" active treatments for animals not currently at the center.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "Treatment Orders", null).addParameter("query.isActive~eq", "true").addParameter("query.Id/Dataset/Demographics/calculated_status~neqornull", "Alive"))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void cageReviewErrors(final Container c, User u, final HtmlStringBuilder msg, boolean notifyOnNone, String requirementSet)
    {
        cageReview(c, u, msg, notifyOnNone, "ERROR", "WARNING: The following cages are too small for the animals currently in them (using " + requirementSet + "), except for animals with height/weight exemption flags:", requirementSet);
    }

    protected void cageReviewWarnings(final Container c, User u, final HtmlStringBuilder msg, boolean notifyOnNone, String requirementSet)
    {
        cageReview(c, u, msg, notifyOnNone, "WARN", "WARNING: The following cages have 5 month olds that will cause the cage to become too small when they turn 6 months:", requirementSet);
    }

    /**
     * then we find all animals with cage size problems
     */
    private void cageReview(final Container c, User u, final HtmlStringBuilder msg, boolean notifyOnNone, String filterTerm, String message, String requirementSet)
    {
        UserSchema us = getEHRLookupsSchema(c, u);
        QueryDefinition qd = us.getQueryDefForTable("cageReview");
        List<QueryException> errors = new ArrayList<>();
        TableInfo ti = qd.getTable(us, errors, true);
        if (null == ti)
            return;

        SQLFragment sql = ti.getFromSQL("t");
        Map<String, Object> params = new HashMap<>();
        params.put("RequirementSet", requirementSet);
        QueryService.get().bindNamedParameters(sql, params);

        sql = new SQLFragment("SELECT * FROM ").append(sql).append(" WHERE t.status = ? ORDER BY room, cage").add(filterTerm);
        SqlSelector ss = new SqlSelector(ti.getSchema(), sql);
        Map<String, Object>[] rows = ss.getMapArray();

        if (rows.length > 0)
        {
            msg.unsafeAppend("<b>").append(message).unsafeAppend("</b><br>");
            for (Map<String, Object> row : rows)
            {
                String room = (String)row.get("room");
                String cage = (String)row.get("cage");
                String sqFtStatus = (String)row.get("sqFtStatus");
                String heightStatus = (String)row.get("heightStatus");

                if (sqFtStatus != null && !sqFtStatus.startsWith("NOTE: "))
                {
                    sqFtStatus = sqFtStatus.replaceAll("\n", ", ");
                    if (room != null)
                        msg.append("Room: ").append(room);

                    if (cage != null)
                        msg.append(" ").append(cage);

                    msg.append(": ").append(sqFtStatus);
                    msg.unsafeAppend("<br>");
                }

                if (heightStatus != null && !heightStatus.startsWith("NOTE: "))
                {
                    heightStatus = heightStatus.replaceAll("\n", ", ");
                    if (room != null)
                        msg.append("Room: ").append(room);

                    if (cage != null)
                        msg.append(" ").append(cage);

                    msg.append(": ").append(heightStatus);

                    msg.unsafeAppend("<br>");
                }
            }

            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view these cages", getExecuteQueryUrl(c, "ehr_lookups", "cageReview", "Problem Cages").addParameter("query.param.RequirementSet", requirementSet))).unsafeAppend("</p>\n");
            msg.unsafeAppend("<hr>\n");
        }
        else if (notifyOnNone)
        {
            msg.unsafeAppend("<b>Cage Size Review:</b><br><br>All cages are within size limits<br><hr>");
        }
    }

    protected void housedInUnavailableCages(final Container c, User u, final HtmlStringBuilder msg)
    {
        UserSchema us = QueryService.get().getUserSchema(u, c, "study");
        TableInfo ti = us.getTable("housedInUnavailableCages");
        TableSelector ts = new TableSelector(ti, null, new Sort("room,cage"));
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" animals housed in cages that should not be available, based on the cage/divider configuration.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "housedInUnavailableCages", null))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<br>");

            final Set<HtmlString> locations = new TreeSet<>();
            ts.forEach(object -> {
                ActionURL url = new ActionURL("ehr", "cageDetails", c).addParameter("room", object.getString("room"));
                locations.add(EmailLinks.link(Objects.toString(object.getString("room"), "") + " / " + Objects.toString(object.getString("cage"), "") + (object.getString("expectedCage") == null ? ".  No record of this cage" : ".  Expected cage: " + object.getString("expectedCage")), url));
            });

            msg.append(HtmlString.join(locations, HtmlString.BR));
            msg.unsafeAppend("<br><hr>\n\n");
        }
    }

    protected void deadAnimalsWithActiveFlags(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/Dataset/Demographics/calculated_status"), "Alive", CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("isActive"), true, CompareType.EQUAL);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("Flags"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" active flags for animals not currently at the center.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "Flags", null).addParameter("query.isActive~eq", "true").addParameter("query.Id/Dataset/Demographics/calculated_status~neqornull", "Alive"))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void deadAnimalsWithActiveNotes(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/Dataset/Demographics/calculated_status"), "Alive", CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("isActive"), true, CompareType.EQUAL);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("Notes"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" active notes for animals not currently at the center.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "Notes", null).addParameter("query.isActive~eq", "true").addParameter("query.Id/Dataset/Demographics/calculated_status~neqornull", "Alive"))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void deadAnimalsWithActiveGroups(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/Dataset/Demographics/calculated_status"), "Alive", CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("isActive"), true, CompareType.EQUAL);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("animal_group_members"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" animals assigned to groups, where the animal is not currently housed at the center.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "animal_group_members", null).addParameter("query.isActive~eq", "true").addParameter("query.Id/Dataset/Demographics/calculated_status~neqornull", "Alive"))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void surgeryCasesRecentlyClosed(final Container c, User u, final HtmlStringBuilder msg)
    {
        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        cal.add(Calendar.DATE, -2);

        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("enddate"), cal.getTime(), CompareType.DATE_GTE);
        filter.addCondition(FieldKey.fromString("category"), "Surgery");
        filter.addCondition(FieldKey.fromString("Id/demographics/calculated_status"), "Alive");

        Sort sort = new Sort("Id/curLocation/room");
        sort.appendSortColumn(FieldKey.fromString("Id/curLocation/cage"), Sort.SortDirection.ASC, false);

        Set<FieldKey> fks = new HashSet<>();
        fks.add(FieldKey.fromString("Id"));
        fks.add(FieldKey.fromString("Id/curLocation/room"));
        fks.add(FieldKey.fromString("Id/curLocation/cage"));
        fks.add(FieldKey.fromString("cagematesAtOpen/roomAtOpen"));
        fks.add(FieldKey.fromString("cagematesAtOpen/cageAtOpen"));
        fks.add(FieldKey.fromString("cagematesAtOpen/cagematesAtOpen"));
        fks.add(FieldKey.fromString("cagematesAtOpen/cagemateCurrentLocations"));
        fks.add(FieldKey.fromString("Id/activeAnimalGroups/groups"));

        TableInfo ti = getStudySchema(c, u).getTable("cases");
        final Map<FieldKey, ColumnInfo> columns = QueryService.get().getColumns(ti, fks);

        TableSelector ts = new TableSelector(ti, columns.values(), filter, sort);
        if (ts.exists())
        {
            msg.unsafeAppend("The following surgery cases were closed in the past 48H:<br>");
            final List<Renderable> rows = new ArrayList<>();
            ts.forEach(object -> {
                Results rs = new ResultsImpl(object, columns);

                String currentLocation = Objects.toString(rs.getString(FieldKey.fromString("Id/curLocation/room")), "");
                if (rs.getString(FieldKey.fromString("Id/curLocation/cage")) != null)
                {
                    currentLocation += " " + rs.getString(FieldKey.fromString("Id/curLocation/cage"));
                }

                String previousLocation = Objects.toString(rs.getString(FieldKey.fromString("cagematesAtOpen/roomAtOpen")), "");
                if (rs.getString(FieldKey.fromString("cagematesAtOpen/cageAtOpen")) != null)
                {
                    previousLocation += " " + rs.getString(FieldKey.fromString("cagematesAtOpen/cageAtOpen"));
                }

                rows.add(TR(
                    TD(rs.getString(FieldKey.fromString("Id"))),
                    TD(prepareStringForCell(currentLocation)),
                    TD(prepareStringForCell(previousLocation)),
                    TD(prepareStringForCell(rs.getString(FieldKey.fromString("cagematesAtOpen/cagematesAtOpen")))),
                    TD(prepareStringForCell(rs.getString(FieldKey.fromString("cagematesAtOpen/cagemateCurrentLocations")))),
                    TD(prepareStringForCell(rs.getString(FieldKey.fromString("Id/activeAnimalGroups/groups"))))));
            });

            msg.append(TABLE(at(border, 1, style, TABLE_STYLE),
                TR(TD("Id"), TD("Current Location"), TD("Location At Case Open"), TD("Cagemates At Open"), TD("Cagemate Current Location(s)"), TD("Active Groups")),
                rows));
            msg.unsafeAppend("<br>");
        }
    }

    private HtmlString prepareStringForCell(String input)
    {
        if (StringUtils.trimToNull(input) == null)
        {
            return HtmlString.EMPTY_STRING;
        }

        return HtmlString.unsafe(PageFlowUtil.filter(input).replace("\n", "<br>"));
    }

    protected void transfersYesterday(final Container c, User u, final HtmlStringBuilder msg)
    {
        msg.unsafeAppend("<b>Transfers yesterday:</b><br><br>");

        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        cal.add(Calendar.DATE, -1);

        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("date"), cal.getTime(), CompareType.DATE_EQUAL);
        Sort sort = new Sort("room");
        sort.appendSortColumn(FieldKey.fromString("cage"), Sort.SortDirection.ASC, false);

        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("Housing"), PageFlowUtil.set("Id", "room", "cage"), filter, sort);
        Map<String, Object>[] rows = ts.getMapArray();
        if (rows.length > 0)
        {
            final Map<String, Integer> roomMap = new TreeMap<>();
            for (Map<String, Object> row : rows)
            {
                String room = (String)row.get("room");
                Integer count = roomMap.get(room);
                if (count == null)
                    count = 0;

                count++;

                roomMap.put(room, count);
            }

            String formatted = getDateFormat(c).format(cal.getTime());
            msg.append("The following transfers took place on ").append(formatted).append(".  ").append(EmailLinks.link("click here to view them", getExecuteQueryUrl(c, "study", "Housing", null).addParameter("query.date~dateeq", formatted))).unsafeAppend("<br>");
            final List<Renderable> tableRows = new ArrayList<>();
            for (String room : roomMap.keySet())
            {
                tableRows.add(TR(
                    TD(room),
                    TD(EmailLinks.link(String.valueOf(roomMap.get(room)), getExecuteQueryUrl(c, "study", "Housing", null).addParameter("query.date~dateeq", "-1d").addParameter("query.room~eq", room)))));
            }
            msg.append(TABLE(at(border, 1, style, TABLE_STYLE), TR(TD("Room"), TD("Total")), tableRows));
            msg.unsafeAppend("<br>");
        }
        else
        {
            msg.append("No transfers took place yesterday");
        }
        msg.unsafeAppend("<hr>\n\n");
    }

    /**
     * we find any blood draws over the allowable limit
     */
    protected void bloodDrawsOverLimit(final Container c, User u, final HtmlStringBuilder msg, int daysInPast)
    {
        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        cal.add(Calendar.DATE, (-1 * daysInPast));

        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/DataSet/Demographics/calculated_status"), "Alive");
        filter.addCondition(FieldKey.fromString("qcstate/label"), EHRService.QCSTATES.RequestDenied.getLabel(), CompareType.NEQ_OR_NULL);

        filter.addCondition(FieldKey.fromString("date"), cal.getTime(), CompareType.DATE_GTE);
        filter.addCondition(FieldKey.fromString("BloodRemaining/availableBlood"), 0, CompareType.LT);

        TableInfo ti = getStudySchema(c, u).getTable("Blood Draws");
        Set<FieldKey> colKeys = new HashSet<>();
        colKeys.add(FieldKey.fromString("BloodRemaining/availableBlood"));
        colKeys.add(FieldKey.fromString("date"));
        colKeys.add(FieldKey.fromString("Id"));
        final Map<FieldKey, ColumnInfo> columns = QueryService.get().getColumns(ti, colKeys);

        TableSelector ts = new TableSelector(ti, columns.values(), filter, null);
        long count = ts.getRowCount();
        final Set<HtmlString> lines = new HashSet<>();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).append(" blood draws within the past ").append(daysInPast).unsafeAppend(" day(s) exceeding the allowable volume.  Note: this warning may include draws scheduled in the future, but have not actually been performed.  Click the IDs below to see more information:</b><br><br>");
            ts.forEach(object -> {
                Results rs = new ResultsImpl(object, columns);

                StringBuilder text = new StringBuilder();
                text.append(rs.getString(getStudy(c).getSubjectColumnName()));
                Double amount = -1.0 * rs.getDouble(FieldKey.fromString("BloodRemaining/availableBlood"));
                text.append(": ").append(DecimalFormat.getNumberInstance().format(amount)).append(" mL overdrawn on ").append(getDateFormat(c).format(rs.getDate(FieldKey.fromString("date"))));

                //String url = getParticipantURL(c, rs.getString(getStudy(c).getSubjectColumnName()));
                ActionURL url = getExecuteQueryUrl(c, "study", "Blood Draws", "With Blood Volume").addParameter("query.Id~eq", rs.getString(getStudy(c).getSubjectColumnName()));
                lines.add(EmailLinks.link(text.toString(), url));
            });

            //simple way to enforce uniqueness
            for (HtmlString line : lines)
            {
                msg.append(line).unsafeAppend("<br>\n");
            }

            msg.unsafeAppend("<hr>\n");
        }
    }

    /**
     * we find any requests where the animal is not assigned to that project
     */
    protected void requestsNotAssignedToProject(Container c, User u, String queryName, String label, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/DataSet/Demographics/calculated_status"), "Alive");
        filter.addCondition(FieldKey.fromString("qcstate/label"), EHRService.QCSTATES.RequestDenied.getLabel(), CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("date"), new Date(), CompareType.DATE_GTE);
        filter.addCondition(FieldKey.fromString("requestid"), null, CompareType.NONBLANK);
        filter.addCondition(FieldKey.fromString("isAssignedToProtocolAtTime"), "Y", CompareType.NEQ_OR_NULL);

        UserSchema us = QueryService.get().getUserSchema(u, c, "study");
        TableInfo ti = us.getTable(queryName);
        TableSelector ts = new TableSelector(ti, filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).append(" ").append(label).unsafeAppend(" requests scheduled today or in the future where the animal is not assigned to the project.</b><br>");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", queryName, "Requests", filter))).unsafeAppend("<br>\n");
            msg.unsafeAppend("<hr>\n");
        }
    }

    /**
     * find any blood draws not yet approved
     */
    protected void findNonApprovedRequests(Container c, User u, String queryName, String label, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/DataSet/Demographics/calculated_status"), "Alive");
        filter.addCondition(FieldKey.fromString("qcstate/label"), EHRService.QCSTATES.RequestPending.getLabel());
        filter.addCondition(FieldKey.fromString("date"), new Date(), CompareType.DATE_GTE);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable(queryName), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.append("WARNING: The following ").append(count).append(" ").append(label).unsafeAppend(" requests that have not been approved or denied yet:<br><br>");
            final Map<String, Integer> counts = new TreeMap<>();
            ts.forEach(rs -> {
                String chargeType = rs.getString("chargeType") == null ? "Not Assigned" : rs.getString("chargeType");
                Integer count1 = counts.get(chargeType);
                if (count1 == null)
                    count1 = 0;

                count1++;
                counts.put(chargeType, count1);
            });

            for (String chargeType : counts.keySet())
            {
                ActionURL url = getExecuteQueryUrl(c, "study", queryName, "Requests", filter);
                if ("Not Assigned".equals(chargeType))
                    url.addParameter("query.chargetype~isblank", "");
                else
                    url.addParameter("query.chargetype~eq", chargeType);
                msg.append(chargeType).append(": ").append(EmailLinks.link(counts.get(chargeType) + " ", url)).unsafeAppend("<br>\n");
            }

            msg.unsafeAppend("<hr>\n");
        }
    }

    /*
     * we find any incomplete requests scheduled today
     */
    protected void incompleteRequests(Container c, User u, String queryName, String label, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/DataSet/Demographics/calculated_status"), "Alive");
        filter.addCondition(FieldKey.fromString("date"), new Date(), CompareType.DATE_EQUAL);
        filter.addCondition(FieldKey.fromString("requestid"), null, CompareType.NONBLANK);
        filter.addCondition(FieldKey.fromString("qcstate/label"), EHRService.QCSTATES.RequestDenied.getLabel(), CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("qcstate/label"), EHRService.QCSTATES.Completed.getLabel(), CompareType.NEQ_OR_NULL);

        UserSchema us = QueryService.get().getUserSchema(u, c, "study");
        TableInfo ti = us.getTable(queryName);
        Set<FieldKey> fks = PageFlowUtil.set(FieldKey.fromString("chargetype"), FieldKey.fromString("qcstate"), FieldKey.fromString("qcstate/Label"));
        final Map<FieldKey, ColumnInfo> cols = QueryService.get().getColumns(ti, fks);
        TableSelector ts = new TableSelector(ti, cols.values(), filter, null);

        long count = ts.getRowCount();
        if (count == 0)
        {
            msg.append("There are no ").append(label).append(" requests scheduled for ").append(getDateFormat(c).format(new Date())).append(" that have not already been performed.\n");
        }
        else
        {
            final String NOT_ASSIGNED = "Not Assigned";
            final Map<String, Integer> summary = new HashMap<>();
            ts.forEach(object -> {
                Results rs = new ResultsImpl(object, cols);
                String chargeType = rs.getString("chargetype") == null ? NOT_ASSIGNED : rs.getString("chargetype");
                Integer count1 = summary.get(chargeType);
                if (count1 == null)
                    count1 = 0;

                count1++;

                summary.put(chargeType, count1);
            });

            msg.append("The following ").append(label).append(" requests are scheduled for ").append(getDateFormat(c).format(new Date())).unsafeAppend(", but have not been marked complete:<p>\n");
            for (String chargeType : summary.keySet())
            {
                msg.append(chargeType).append(": ");
                ActionURL url = getExecuteQueryUrl(c, "study", queryName, "Requests", filter);
                if (NOT_ASSIGNED.equals(chargeType))
                    url.addParameter("query.chargetype~isblank", "");
                else
                    url.addParameter("query.chargetype~eq", chargeType);
                msg.append(EmailLinks.link(String.valueOf(summary.get(chargeType)), url)).unsafeAppend("<br>\n");
            }
        }

        msg.unsafeAppend("<hr>\n");
    }

    /**
     * we find any current or future blood draws where the animal is not alive
     */
    protected void bloodDrawsOnDeadAnimals(Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/DataSet/Demographics/calculated_status"), "Alive", CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("qcstate/label"), EHRService.QCSTATES.RequestDenied.getLabel(), CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("date"), new Date(), CompareType.DATE_GTE);
        filter.addCondition(FieldKey.fromString("taskid"), null, CompareType.ISBLANK);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("blood"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" current or scheduled blood draws for animals not currently at the center.</b><br>");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "blood", null).addParameter("query.date~dategte", getDateFormat(c).format(new Date())).addParameter("query.Id/DataSet/Demographics/calculated_status~neqornull", "Alive"))).unsafeAppend("<br>\n");
            msg.unsafeAppend("<hr>\n");
        }
    }

    /**
     * Displays any animal groups with members in multiple rooms, excluding the hospital
     */
    protected void animalGroupsAcrossRooms(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("totalRooms"), 1, CompareType.GT);

        TableInfo ti = getStudySchema(c, u).getTable("animalGroupLocationSummary");
        List<FieldKey> colKeys = new ArrayList<>();
        colKeys.add(FieldKey.fromString("groupId"));
        colKeys.add(FieldKey.fromString("groupId/name"));
        colKeys.add(FieldKey.fromString("roomSummary"));
        final Map<FieldKey, ColumnInfo> columns = QueryService.get().getColumns(ti, colKeys);

        TableSelector ts = new TableSelector(ti, columns.values(), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" animal groups with members located in more than 1 room, excluding hospital rooms.  This is not always an error, but may indicate that group designations need to be updated for some of the animals.</b><br>");
            final ActionURL url = getExecuteQueryUrl(c, "study", "animalGroupLocationSummary", null).addParameter("query.totalRooms~gt", "1");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", url)).unsafeAppend("<br><br>\n");

            final List<Renderable> rows = new ArrayList<>();
            ts.forEach(object -> {
                ResultsImpl rs = new ResultsImpl(object, columns);
                HtmlString summary = formatMultiLineSummary(rs.getString(FieldKey.fromString("roomSummary")));

                ActionURL groupUrl = new ActionURL("ehr", "animalGroupDetails", c).addParameter("groupId", rs.getInt("groupId"));

                String group = rs.getString(FieldKey.fromString("groupId/name"));
                ActionURL url2 = url.clone().addParameter("query.groupId/name~eq", group);
                rows.add(TR(
                    TD(at(style, "vertical-align:top;"), EmailLinks.link(Objects.toString(group, "") + ":", groupUrl)),
                    TD(EmailLinks.link(summary, url2))));
            });
            msg.append(TABLE(at(border, 1, style, TABLE_STYLE), rows));
            msg.unsafeAppend("<hr>\n");
       }
    }

    /**
     * Displays any animals with duplicate flags, where duplicates are enforced
     */
    protected void duplicateFlags(Container c, User u, final HtmlStringBuilder msg)
    {
        TableInfo ti = getStudySchema(c, u).getTable("flagDuplicates");
        TableSelector ts = new TableSelector(ti);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" animals with duplicate active flags from the same category.</b><br>");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "flagDuplicates", null))).unsafeAppend("<br>\n");
            msg.unsafeAppend("<hr>\n");
        }
    }

    /**
     *  Created by Kollil, 10/25
     *  Get a list of tasks daily on a rolling 7 day window to review for QC.
     *  This will allow techs to see what new IDs were created by whom, and review for accuracy,
     *  housing history, group ids and flags.
     *  Refer tkt # 13504
     */
    protected void newBirthTasks(final Container c, User u, final HtmlStringBuilder msg)
    {
        if (QueryService.get().getUserSchema(u, c, "onprc_ehr") == null) {
            msg.unsafeAppend("<b>Warning: The onprc_ehr schema has not been enabled in this folder, so the alert cannot run!<p><hr>");
            return;
        }

        //Get birth tasks
        TableInfo ti = QueryService.get().getUserSchema(u, c, "onprc_ehr").getTable("NewBirthTasks", ContainerFilter.Type.AllFolders.create(c, u));
        TableSelector ts = new TableSelector(ti, null, null);
        long count = ts.getRowCount();

        if (count > 0) {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" new birth(s) found in last 7 days.</b><br>");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "onprc_ehr", "NewBirthTasks", null))).unsafeAppend("</p>\n");
            msg.unsafeAppend("<hr>");
        }

    }

    /**
     *  Created by Kollil, 9/6/23
     *  Get the new animals found with the flag, "NHPR NOTE: BCG Vaccinated".
     */
    protected void BCGVaccineFlags(Container c, User u, final HtmlStringBuilder msg)
    {
        TableInfo ti = getStudySchema(c, u).getTable("BCGVaccinatedFlags");
        TableSelector ts = new TableSelector(ti);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>ALERT: ").append(count).unsafeAppend(" new animal(s) found with the flag, \"NHPR NOTE: BCG Vaccinated\" added yesterday.</b><br>");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "BCGVaccinatedFlags", null))).unsafeAppend("<br>\n");
            msg.unsafeAppend("<hr>\n");
        }
    }

    /**
     * Displays any animals double-assigned to animal groups
     */
    protected void duplicateGroupMembership(Container c, User u, final HtmlStringBuilder msg)
    {
        TableInfo ti = getStudySchema(c, u).getTable("animalGroupMemberDuplicates");
        TableSelector ts = new TableSelector(ti, Collections.singleton("Id"), null, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" animals actively assigned to multiple animal groups.</b><br>");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "animalGroupMemberDuplicates", null))).unsafeAppend("<br>\n");
            msg.unsafeAppend("<hr>\n");
        }
    }

    protected void getU42Assignments(Container c, User u, final HtmlStringBuilder msg)
    {
        String U42 = ONPRC_EHRManager.U42_PROJECT;
        TableInfo ti = getStudySchema(c, u).getTable("demographics");
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/activeAssignments/projects"), U42, CompareType.EQUAL);
        filter.addCondition(FieldKey.fromString("Id/curLocation/room/housingType/value"), "Cage Location", CompareType.EQUAL);
        filter.addCondition(FieldKey.fromString("Id/curLocation/area"), "Hospital", CompareType.NEQ_OR_NULL);

        TableSelector ts = new TableSelector(ti, Collections.singleton("Id"), filter, null);
        long count = ts.getRowCount();

        if (count == 0)
        {
            msg.unsafeAppend("<b>WARNING: this alert did not find any animals assigned to U42 (").append(U42).unsafeAppend(") in caged locations.</b>  This probably indicates a problem with the alert, or perhaps the U42 project # has changed.<p><hr>");
            return;
        }

        String level = null;
        if (count > 75)
        {
            level = "ALERT";
        }
        else if (count > 65)
        {
            level = "WARNING";
        }

        if (level != null)
        {
            msg.unsafeAppend("<b>").append(level).append(": There are ").append(count).append(" animals single-assigned to U42 (").append(U42).unsafeAppend(") that are housed in cage locations, excluding the hospital area.</b><br>");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "Demographics", "By Location").addParameter("query.Id/curLocation/room/housingType/value~eq", "Cage Location").addParameter("query.Id/curLocation/area~neqornull", "Hospital").addParameter("query.Id/activeAssignments/projects~eq", U42))).unsafeAppend("<br>\n");
            msg.unsafeAppend("<hr>\n");
        }
    }

    /**
     * Displays any infants not housed with the dam
     */
    protected void infantsNotWithMother(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/age/ageInDays"), 180, CompareType.LTE);
        //Added by Kollil, 6/11. Excluding the Guinea pigs & Rabbits and showing only primates
        //filter.addCondition(FieldKey.fromString("Id/demographics/species/common"), "GUINEA PIG;RABBIT", CompareType.CONTAINS_NONE_OF);
        filter.addCondition(FieldKey.fromString("Id/demographics/species/common"), "GUINEA PIG", CompareType.NEQ);
        filter.addCondition(FieldKey.fromString("Id/demographics/calculated_status"), "Alive", CompareType.EQUAL);
        // Changed by Kolli on 3/6/2020
        /*Rm 191 used to be a nursery, but below are the current rooms where infants are likely to be housed without dams. Can you exclude these rooms, rather than ASB RM 191?
        ASB RM 213
        ASB RM 236
        ASB RM 240
        ASB RM 185
        COL RM 4
        */
        //Added ASB 239 to this list on 5/14/2020 by kollil
        //Added ASB 234 to this list on 4/19/2023 by kollil, EHR tkt #9378
        filter.addCondition(FieldKey.fromString("Id/curLocation/room"), "ASB RM 234", CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("Id/curLocation/room"), "ASB RM 213", CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("Id/curLocation/room"), "ASB RM 236", CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("Id/curLocation/room"), "ASB RM 240", CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("Id/curLocation/room"), "ASB RM 185", CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("Id/curLocation/room"), "ASB RM 239", CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("Id/curLocation/room"), "COL RM 4", CompareType.NEQ_OR_NULL);
        filter.addCondition(FieldKey.fromString("withMother"), 0, CompareType.EQUAL);

        TableInfo ti = getStudySchema(c, u).getTable("infantsSeparateFromMother");

        Set<FieldKey> fieldKeys = new HashSet<>();
        fieldKeys.add(FieldKey.fromString("Id"));
        fieldKeys.add(FieldKey.fromString("Id/curLocation/room"));
        fieldKeys.add(FieldKey.fromString("Id/curLocation/cage"));
        final Map<FieldKey, ColumnInfo> cols = QueryService.get().getColumns(ti, fieldKeys);

        TableSelector ts = new TableSelector(ti, cols.values(), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>NOTE: There are ").append(count).unsafeAppend(" animals under 180 days old not housed with their dam or foster dam, excluding animals in locations ASB RM 185, ASB RM 213, ASB RM 234, ASB RM 236, ASB RM 239, ASB RM 240 & COL RM 4</b><br><br>");
            ts.forEach(object -> {
                ResultsImpl rs = new ResultsImpl(object, cols);
                String subjectId = rs.getString(getStudy(c).getSubjectColumnName());
                String location = Objects.toString(rs.getString(FieldKey.fromString("Id/curLocation/room")), "");
                String cage = rs.getString(FieldKey.fromString("Id/curLocation/cage"));
                if (cage != null)
                    location += " " + cage;

                ActionURL url = getParticipantURL(c, subjectId);
                msg.append(EmailLinks.link(subjectId + " (" + location + ")", url)).unsafeAppend("<br>\n");
            });
            msg.unsafeAppend("<hr>\n");
        }
    }

    /**
     * Displays any suspicious drug entries in the last 4 days
     */
    protected void suspiciousMedications(Container c, User u, final HtmlStringBuilder msg)
    {
        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        cal.add(Calendar.DATE, -4);

        int minValue = 2;
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("created"), cal.getTime(), CompareType.DATE_GTE);
        filter.addCondition(FieldKey.fromString("qcstate/PublicData"), true);
        filter.addCondition(FieldKey.fromString("code/meaning"), "ketamine;telazol", CompareType.CONTAINS_ONE_OF);
        filter.addCondition(FieldKey.fromString("amount"), minValue, CompareType.LT);
        filter.addCondition(FieldKey.fromString("amount_units"), "mg", CompareType.CONTAINS);

        TableInfo ti = getStudySchema(c, u).getTable("Drug Administration");

        TableSelector ts = new TableSelector(ti, PageFlowUtil.set(ti.getColumn("Id"), ti.getColumn("date"), ti.getColumn("amount"), ti.getColumn("amount_units")), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).append(" drug entries since ").append(getDateFormat(c).format(cal.getTime())).append(" for ketamine or telazol using mgs listing an amount less than ").append(minValue).unsafeAppend("</b><br>");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "Drug Administration", null).addParameter("query.created~dategte", getDateFormat(c).format(cal.getTime())).addParameter("query.code/meaning~containsoneof", "ketamine;telazol").addParameter("query.amount_units~contains", "mg").addParameter("query.qcstate/PublicData~eq", "true").addParameter("query.amount~lt", minValue))).unsafeAppend("<br>\n");
            msg.unsafeAppend("<hr>\n");
        }


        int maxValue = 300;
        SimpleFilter filter2 = new SimpleFilter(FieldKey.fromString("created"), cal.getTime(), CompareType.DATE_GTE);
        filter2.addCondition(FieldKey.fromString("qcstate/PublicData"), true);
        filter2.addCondition(FieldKey.fromString("code/meaning"), "ketamine;telazol", CompareType.CONTAINS_ONE_OF);
        filter2.addCondition(FieldKey.fromString("amount"), maxValue, CompareType.GT);
        filter2.addCondition(FieldKey.fromString("amount_units"), "mg", CompareType.CONTAINS);

        TableSelector ts2 = new TableSelector(ti, PageFlowUtil.set(ti.getColumn("Id"), ti.getColumn("date"), ti.getColumn("amount"), ti.getColumn("amount_units")), filter2, null);
        long count2 = ts2.getRowCount();
        if (count2 > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count2).append(" drug entries since ").append(getDateFormat(c).format(cal.getTime())).append(" for ketamine or telazol using mgs listing an amount greater than ").append(maxValue).unsafeAppend("</b><br>");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "Drug Administration", null).addParameter("query.created~dategte", getDateFormat(c).format(cal.getTime())).addParameter("query.code/meaning~containsoneof", "ketamine;telazol").addParameter("query.amount_units~contains", "mg").addParameter("query.qcstate/PublicData~eq", "true").addParameter("query.amount~gt", maxValue))).unsafeAppend("<br>\n");
            msg.unsafeAppend("<hr>\n");
        }
    }

    protected static final String TABLE_STYLE = "border-collapse: collapse;";
    protected static final String CELL_BORDER = "border: 1px solid black;";

    /** A table whose bold header row has a background color. For one without a color, use EmailTables.bordered(). */
    protected static Renderable colorHeaderTable(String headerColor, List<String> headers, List<Renderable> rows)
    {
        return colorHeaderTable(TABLE_STYLE, headerColor, headers, rows);
    }

    protected static Renderable colorHeaderTable(String tableStyle, String headerColor, List<String> headers, List<Renderable> rows)
    {
        return TABLE(at(border, 1, style, tableStyle),
            TR(at(bgcolor, headerColor, style, "font-weight: bold;"), headers.stream().map(DOM::TD)),
            rows);
    }

    /** One cell per column, showing its value as encoded text, or blank if null */
    protected static List<Renderable> textCells(Results rs, String... columns) throws SQLException
    {
        List<Renderable> cells = new ArrayList<>();
        for (String column : columns)
            cells.add(TD(rs.getString(column)));
        return cells;
    }

    /** Same as textCells(), but each cell has its own black border */
    protected static List<Renderable> borderedCells(Results rs, String... columns) throws SQLException
    {
        List<Renderable> cells = new ArrayList<>();
        for (String column : columns)
            cells.add(TD(at(style, CELL_BORDER), rs.getString(column)));
        return cells;
    }

    // Breaks a newline-separated summary after each parenthesized entry, encoding the text first
    private static HtmlString formatMultiLineSummary(@Nullable String summary)
    {
        if (summary == null)
            return HtmlString.EMPTY_STRING;
        return HtmlString.unsafe(PageFlowUtil.filter(summary).replace(")\n", ")<br>").replace("\n", " / "));
    }

    protected ActionURL getParticipantURL(Container c, String id)
    {
        return new ActionURL("ehr", "participantView", c).addParameter("participantId", id);
    }

    protected void offspringWithMother(final Container c, User u, final HtmlStringBuilder msg, int limit)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("ageInDays"), limit, CompareType.GTE);
        filter.addCondition(FieldKey.fromString("room/housingType/value"), "Cage Location", CompareType.EQUAL);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("offspringWithMother"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).append(" offspring over ").append(limit).unsafeAppend(" days old that are still in cage with their mother</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "offspringWithMother", null).addParameter("query.room/housingType/value~eq", "Cage Location").addParameter("query.ageInDays~gte", limit))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void assignmentsWithoutReleaseCondition(final Container c, User u, final HtmlStringBuilder msg)
    {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DATE, -60);

        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("enddate"), null, CompareType.NONBLANK);
        filter.addCondition(FieldKey.fromString("enddate"), cal.getTime(), CompareType.DATE_GTE);
        filter.addCondition(FieldKey.fromString("releaseCondition"), null, CompareType.ISBLANK);
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("assignment"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).append(" assignment records ended since ").append(getDateFormat(c).format(cal.getTime())).unsafeAppend(" that lack a release condition.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "assignment", null, filter))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void demographicsDeathMismatch(final Container c, User u, final HtmlStringBuilder msg)
    {
        String demographicsTable = getStudy(c).getDatasetByLabel("demographics").getDomain().getStorageTableName();
        String deathTable = getStudy(c).getDatasetByLabel("deaths").getDomain().getStorageTableName();

        SQLFragment sql = new SQLFragment("SELECT d1.participantid FROM studyDataset." + demographicsTable + " d1\n" +
                "JOIN studyDataset." + deathTable + " d2 ON (d1.participantid = d2.participantid)\n" +
                "where d1.death is null OR CAST(d1.death AS DATE) != CAST(d2.date AS DATE)"
        );

        SqlSelector ss = new SqlSelector(DbScope.getLabKeyScope(), sql);
        List<String> ids = ss.getArrayList(String.class);
        if (!ids.isEmpty())
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(ids.size()).unsafeAppend(" demographics records where the death date does not match the death table.</b><br>\n");
            msg.append(HtmlString.join(ids.stream().map(HtmlString::of).toList(), HtmlString.BR));
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void demographicsBirthMismatch(final Container c, User u, final HtmlStringBuilder msg)
    {
        String demographicsTable = getStudy(c).getDatasetByLabel("demographics").getDomain().getStorageTableName();
        String deathTable = getStudy(c).getDatasetByLabel("birth").getDomain().getStorageTableName();

        SQLFragment sql = new SQLFragment("SELECT d1.participantid FROM studyDataset." + demographicsTable + " d1\n" +
                "JOIN studyDataset." + deathTable + " d2 ON (d1.participantid = d2.participantid)\n" +
                "where d1.birth is null OR CAST(d1.birth AS DATE) != CAST(d2.date AS DATE)"
        );

        SqlSelector ss = new SqlSelector(DbScope.getLabKeyScope(), sql);
        List<String> ids = ss.getArrayList(String.class);
        if (!ids.isEmpty())
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(ids.size()).unsafeAppend(" demographics records where the birth date does not match the birth table.</b><br>\n");
            msg.append(HtmlString.join(ids.stream().map(HtmlString::of).toList(), HtmlString.BR));
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void demographicsBirthDetailsMismatch(final Container c, User u, final HtmlStringBuilder msg)
    {
        String demographicsTable = getStudy(c).getDatasetByLabel("demographics").getDomain().getStorageTableName();
        String birthTable = getStudy(c).getDatasetByLabel("birth").getDomain().getStorageTableName();

        SQLFragment sql = new SQLFragment("SELECT d1.participantid FROM studyDataset." + demographicsTable + " d1\n" +
                "JOIN studyDataset." + birthTable + " d2 ON (d1.participantid = d2.participantid)\n" +
                "where " +
                    "(COALESCE(d1.species, '') != COALESCE(d2.species, '')) OR " +
                    "(COALESCE(d1.gender, '') != COALESCE(d2.gender, '')) OR" +
                    "(COALESCE(d1.geographic_origin, '') != COALESCE(d2.geographic_origin, ''))"
        );

        SqlSelector ss = new SqlSelector(DbScope.getLabKeyScope(), sql);
        List<String> ids = ss.getArrayList(String.class);
        if (!ids.isEmpty())
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(ids.size()).unsafeAppend(" demographics records where the species, gender or geographic origin listed in the birth table does not match the value listed in the birth table.  This is a relatively minor issue not visible to any users, but should be investigated.</b><br>\n");
            msg.append(HtmlString.join(ids.stream().map(HtmlString::of).toList(), HtmlString.BR));
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void notesEndingToday(final Container c, User u, final HtmlStringBuilder msg, @Nullable List<String> includedCategories, @Nullable List<String> excludedCategories)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("enddate"), new Date(), CompareType.DATE_EQUAL);
        if (includedCategories != null)
        {
            filter.addCondition(FieldKey.fromString("category"), includedCategories, CompareType.IN);
        }

        if (excludedCategories != null)
        {
            filter.addCondition(FieldKey.fromString("category"), excludedCategories, CompareType.NOT_IN);
        }

        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("notes"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>There are ").append(count).unsafeAppend(" notes ending today.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "notes", null, filter))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }

        SimpleFilter filter2 = new SimpleFilter(FieldKey.fromString("actiondate"), new Date(), CompareType.DATE_EQUAL);
        if (includedCategories != null)
        {
            filter2.addCondition(FieldKey.fromString("category"), includedCategories, CompareType.IN);
        }

        if (excludedCategories != null)
        {
            filter2.addCondition(FieldKey.fromString("category"), excludedCategories, CompareType.NOT_IN);
        }

        TableSelector ts2 = new TableSelector(getStudySchema(c, u).getTable("notes"), filter2, null);
        long count2 = ts2.getRowCount();
        if (count2 > 0)
        {
            msg.unsafeAppend("<b>There are ").append(count2).unsafeAppend(" notes with an action date of today.</b><br>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "notes", null, filter2))).unsafeAppend("<br>\n\n");
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void hospitalAnimalsWithoutCase(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/curLocation/area"), "Hospital", CompareType.EQUAL);
        filter.addCondition(FieldKey.fromString("Id/curLocation/room/housingType/value"), "Cage Location", CompareType.EQUAL);
        filter.addCondition(FieldKey.fromString("Id/activeCases/categories"), "Clinical", CompareType.DOES_NOT_CONTAIN);

        TableInfo ti = getStudySchema(c, u).getTable("demographics");

        TableSelector ts = new TableSelector(ti, Collections.singleton(ti.getColumn("Id")), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" animals in a room marked as hospital that do not have an open clinical case</b><br>");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", getExecuteQueryUrl(c, "study", "demographics", "By Location", filter))).unsafeAppend("<br>\n");
            msg.unsafeAppend("<hr>\n");
        }
    }
}
