/*
 * Copyright (c) 2027 LabKey Corporation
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
import org.apache.commons.lang3.time.DateUtils;
import org.jetbrains.annotations.Nullable;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.labkey.api.data.Container;
import org.labkey.api.data.DbSchema;
import org.labkey.api.data.DbSchemaType;
import org.labkey.api.data.PropertyManager;
import org.labkey.api.data.SimpleFilter;
import org.labkey.api.data.Table;
import org.labkey.api.data.TableInfo;
import org.labkey.api.ehr.EHRService;
import org.labkey.api.exp.PropertyType;
import org.labkey.api.exp.property.Domain;
import org.labkey.api.exp.property.DomainProperty;
import org.labkey.api.ldk.notification.Notification;
import org.labkey.api.module.Module;
import org.labkey.api.module.ModuleLoader;
import org.labkey.api.qc.DataState;
import org.labkey.api.qc.DataStateManager;
import org.labkey.api.query.QueryDefinition;
import org.labkey.api.query.QueryService;
import org.labkey.api.query.QueryUpdateServiceTestUtil;
import org.labkey.api.query.SchemaKey;
import org.labkey.api.query.UserSchema;
import org.labkey.api.security.permissions.AbstractContainerScopingTest;
import org.labkey.api.settings.AppProps;
import org.labkey.api.settings.LookAndFeelProperties;
import org.labkey.api.study.Dataset;
import org.labkey.api.study.StudyService;
import org.labkey.api.study.TimepointType;
import org.labkey.api.test.TestTimeout;
import org.labkey.api.util.HtmlString;
import org.labkey.api.util.PageFlowUtil;
import org.labkey.api.view.ActionURL;
import org.labkey.onprc_ehr.ONPRC_EHRModule;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.labkey.api.ldk.notification.EmailBodyAssert.assertContains;
import static org.labkey.api.ldk.notification.EmailBodyAssert.assertNoEncodedTags;

/** Saved queries named like the modules' own return fixed rows. Only the tables that can't be replaced that way hold real data. */
@TestTimeout(600)
public class ColonyAlertsNotificationTestCase extends AbstractContainerScopingTest
{
    private static final String STUDY = "study";

    private static final String ID = "<i>R1</i> & co";
    private static final String ID_2 = "R2";
    private static final String ID_3 = "<i>R3</i> & co";
    private static final String ROOM = "<i>Room</i> & 1";
    private static final String CAGE = "<i>Cage</i> & 1";
    private static final String AREA = "<i>Area</i> & 1";
    private static final String BUILDING = "<i>Building</i> & 1";
    private static final String SPECIES = "<i>Rhesus</i> & 1";
    private static final String GENDER = "<i>Pending</i> & 1";
    private static final String ORIGIN = "<i>India</i> & 1";
    private static final String STATUS = "<i>Alive</i> & 1";
    private static final String VET = "<i>Vet</i> & 1";
    private static final String GROUP = "<i>Group</i> & 1";
    private static final String CATEGORY = "<i>GI</i> & 1";
    private static final String CHARGE_TYPE = "<i>DCM</i> & 1";
    private static final String TEXT = "<i>Text</i> & more";

    /** Every query the notifications use. Columns are VARCHAR unless a type follows the colon. An arrow makes a lookup to another study query. */
    private static final String QUERIES = """
        study.testAnimals = Id, Dataset>testDatasets.Id, demographics>demographics.Id, curLocation>testLocations.Id, age>testAges.Id, MostRecentWeight>testWeights.Id, activeAssignments>testAssignments.Id, activeAnimalGroups>testGroups.Id, birth>testBirths.Id, assignedVet>testVets.Id, activeCases>testCases.Id
        study.testDatasets = Id, Demographics>demographics.Id
        study.testLocations = Id, area, room>testRooms.room, room_sortValue, cage, cage_sortValue
        study.testRooms = room, area, housingType>testHousingTypes.id, sort_order:INTEGER
        study.testHousingTypes = id, value
        study.testAges = Id, AgeFriendly, ageInDays:INTEGER, AgeInYears:DOUBLE
        study.testWeights = Id, MostRecentWeightDate:TIMESTAMP, DaysSinceWeight:INTEGER
        study.testAssignments = Id, projects, numActiveAssignments:INTEGER, numResourceAssignments:INTEGER
        study.testGroups = Id, groups, totalGroups:INTEGER
        study.testBirths = Id, birth_condition>testBirthConditions.id
        study.testBirthConditions = id, alive:BOOLEAN
        study.testVets = Id, assignedVet
        study.testCases = Id, categories
        study.testSpecies = code, common
        study.testGenders = code, meaning
        study.testStates = rowid:INTEGER, label, PublicData:BOOLEAN
        study.testUsers = id, DisplayName
        study.testCagemates = id, roomAtOpen, cageAtOpen, cagematesAtOpen, cagemateCurrentLocations
        study.testGroupNames = rowid:INTEGER, name, majorityLocation>testMajorityLocations.rowid
        study.testMajorityLocations = rowid, majorityLocation
        study.testBlood = id, availableBlood:DOUBLE
        study.testFlags = id, category, value
        study.testProjects = project, protocol
        study.testCodes = code, meaning
        study.demographics = Id, calculated_status, species>testSpecies.code, gender>testGenders.code, geographic_origin, birth:TIMESTAMP
        study.birth = Id, date:TIMESTAMP, remark, gender, qcstate:INTEGER>testStates.rowid
        study.flags = Id, isActive:BOOLEAN, daysElapsed:INTEGER, flag>testFlags.id
        study.assignment = Id, isActive:BOOLEAN, project>testProjects.project, enddate:TIMESTAMP, releaseCondition
        study.housing = Id, date:TIMESTAMP, enddate:TIMESTAMP, room, cage, daysInArea:INTEGER
        study.ParentageDamMismatch = Id, area, geneticdam, observeddam
        study.housingMixedViralStatus = area, room, viralStatuses, distinctStatuses:INTEGER
        study.housingProblems = Id
        study.cases = Id, enddate:TIMESTAMP, category, isOpen:BOOLEAN, isActive:BOOLEAN, cagematesAtOpen>testCagemates.id, daysSinceLastRounds:INTEGER, assignedvet>testUsers.id, allProblemCategories
        study.animalGroupInfantsNotAssigned = Id, matchesDamGroup:BOOLEAN, birth:TIMESTAMP
        study.birthHousingDiscrepancies = Id, date:TIMESTAMP
        study.infantSPFStatusDiscrepancies = Id, matchesDamStatus:BOOLEAN, dam, birth:TIMESTAMP
        study.duplicateAssignments = Id
        study.parentsYoungerThanOffspring = Id
        study.parentsWrongGenderOrSpecies = Id
        study.pregnancyGestationOverdue = Id, thirty_days_pastGestation_date:TIMESTAMP
        study.pregnancyChecks = Id
        study.Notes_WithLocation = Id, actiondate:TIMESTAMP, date:TIMESTAMP, enddate:TIMESTAMP, category
        study.Flags_WithLocation = Id, date:TIMESTAMP, enddate:TIMESTAMP
        study.notes = Id, actiondate:TIMESTAMP, enddate:TIMESTAMP, category, isActive:BOOLEAN
        study.TreatmentSchedulePostOpFasts = Id, location, date, enddate, project, procedurename, instructions, remark, FirstContact, SecondContact, ThirdContact, createdby, created, LabPhoneNum, status
        study.PMIC_ServicesRequestAlert = Id, date:TIMESTAMP
        study.BirthInitialHousingMismatch = Id
        study.geographicOriginConflicts = Id
        study.HousingCheck = Id
        study.Problem List = Id, isActive:BOOLEAN
        study.Treatment Orders = Id, isActive:BOOLEAN
        study.housedInUnavailableCages = Id, room, cage, expectedCage
        study.animal_group_members = Id, isActive:BOOLEAN
        study.Blood Draws = Id, date:TIMESTAMP, qcstate:INTEGER>testStates.rowid, BloodRemaining>testBlood.id
        study.blood = Id, date:TIMESTAMP, qcstate:INTEGER>testStates.rowid, taskid, requestid, chargetype, isAssignedToProtocolAtTime
        study.drug = Id, date:TIMESTAMP, qcstate:INTEGER>testStates.rowid, taskid, requestid, chargetype, isAssignedToProtocolAtTime
        study.animalGroupLocationSummary = groupId:INTEGER>testGroupNames.rowid, roomSummary, totalRooms:INTEGER
        study.flagDuplicates = Id
        study.BCGVaccinatedFlags = Id
        study.animalGroupMemberDuplicates = Id
        study.infantsSeparateFromMother = Id, withMother:INTEGER
        study.Drug Administration = Id, date:TIMESTAMP, created:TIMESTAMP, qcstate:INTEGER>testStates.rowid, code>testCodes.code, amount:DOUBLE, amount_units
        study.offspringWithMother = Id, ageInDays:INTEGER, room>testRooms.room
        study.Matings = Id, daysElapsed:INTEGER
        study.pregnantAnimals = Id
        study.demographicsMostRecentTBDate = Id, MonthsUntilDue:INTEGER, flags
        study.demographicsPE = Id, daysUntilNextExam:INTEGER
        study.animalGroupProblemSummary = Id, groupId:INTEGER>testGroupNames.rowid, category, totalIds:INTEGER, totalIdWithProblems:INTEGER, pctWithProblem:DOUBLE
        study.roomProblemSummary = Id, room>testRooms.room, category, totalIds:INTEGER, totalIdWithProblems:INTEGER, pctWithProblem:DOUBLE
        study.DVMAlertforAlopeciaCases = Id, date, Room, Cage, AlertObservationDate, AlopeciaScore, performedby, enteredSincevetReview, AssignedVet, BehaviorCaseOpenDate, VetReviewDueDate
        study.demographics_Vet_Assignment_Alert = Id, calculated_status, earliestRemarkSinceReview:TIMESTAMP, lastVetReview:TIMESTAMP, assignedVet
        study.SLAOccupiedLocations = room, building, Date, Animal_Count, Cage_Count
        study.pathAssignmentData = Id, Sex, AgeInYearsRounded, project, Investigator, Title, date, enddate, projectedRelease, projectedReleaseCondition, assignCondition, releaseCondition
        study.AssignmentsUnderTheAge = Id
        study.AssignmentPoolUnderTheAge = Id
        study.AssignmentsStartingNext1to14Days = Id
        study.AssignmentsStartedPast1to7Days = Id
        study.AssignmentsCreatedInPast1Day = Id, Sex, Room, Cage, Species, project, Protocol, Title, ProjectInvestigator, AssignDate, ReleaseDate, ProjectedReleaseDate, assignmentType, assignCondition, projectedReleaseCondition, ConditionAtRelease
        study.AssignmentsReleasedInPast1Day = Id, Sex, Room, Cage, Species, project, Protocol, Title, ProjectInvestigator, AssignDate, ReleaseDate, ProjectedReleaseDate, assignmentType, assignCondition, projectedReleaseCondition, ConditionAtRelease
        study.AlopeciaScoreMissingBehaviorCases = Id, species, gender, ageinYearsRounded, area, room, cage, MostRecentAlopeciaScore, date:TIMESTAMP, performedby
        study.mostRecentObservationsBehavior = Id, isActive:BOOLEAN
        study.pairingIdConflicts = Id
        study.demographicsDaysAlone = Id, cagemates:INTEGER, daysAlone:INTEGER
        study.pairingSeparations = Id
        study.pairDifferences = Id, animalsInCage1, room1, cage1, changeType, room2, cage2, pairObservations
        study.housingPairingSummary = category, totalAnimals:INTEGER
        ehr.missingCages = room, cage
        ehr.missingRooms = room
        ehr.projectTotalActivelyAssigned = project:INTEGER, activeAssignments:INTEGER
        ehr_lookups.cagesMissingColumn = cage
        ehr_lookups.housingTypes = rowid:INTEGER, value
        ehr_lookups.roomUtilization = room, CagesEmpty:INTEGER, TotalAnimals:INTEGER
        ehr_lookups.cageReview = room, cage, sqFtStatus, heightStatus, status
        onprc_ehr.NewBirthTasks = Id
        onprc_ehr.MedsEndDateAlert = Id, date, enddate, frequency, treatmenttimes, project, code, volumewithunits, concentrationwithunits, amountwithunits, route, performedby, remark, reason, modifiedby, modified, category, qcstate, taskid
        onprc_ehr.NHP_Training_BehaviorAlert = Id
        onprc_ehr.Procedures_Missing_PainLevels = Id, project, date, name, PainCategories
        onprc_ehr.NewProcedures_missing_PainLevels = ProcedureName, USDAPainCategories, Category, IsMajor, Active
        onprc_ehr.housing_transfers = Id, InDate, Building, Area, Room, Cage, housingType, housingCondition, ReasonForMove, Remark, TotalAnimals:INTEGER, ActiveClinicalTreatment, ActiveDiets
        onprc_ehr.SoonExpiringLongTermMeds = Id, date, enddate, AssignedVet, Room, frequency, treatmentTimes, Treatment, volume, concentration, amount, route, remark
        extscheduler.PMIC_Scheduler_Daily = resourceid, startdate, enddate, name, alias, quantity, comments, color, room, bldg
        extscheduler.PMIC_Scheduler_Weekly = resourceid, startdate, enddate, name, alias, quantity, comments, color, room, bldg
        """;

    private static final Map<String, String> PARAMETERS = Map.of(
        "study.HousingCheck", "MINDATE TIMESTAMP",
        "study.animalGroupProblemSummary", "StartDate TIMESTAMP, EndDate TIMESTAMP",
        "study.roomProblemSummary", "StartDate TIMESTAMP, EndDate TIMESTAMP",
        "study.pairDifferences", "Date1 TIMESTAMP, Date2 TIMESTAMP",
        "ehr_lookups.cageReview", "RequirementSet VARCHAR");

    private record Column(String name, String type, @Nullable String lookupQuery, @Nullable String lookupColumn)
    {
        private static final Pattern SPEC = Pattern.compile("(\\w+)(?::(\\w+))?(?:>(\\w+)\\.(\\w+))?");

        static Column parse(String spec)
        {
            Matcher m = SPEC.matcher(spec);
            assertTrue(spec, m.matches());
            return new Column(m.group(1), Objects.requireNonNullElse(m.group(2), "VARCHAR"), m.group(3), m.group(4));
        }
    }

    private static final Map<String, List<Column>> COLUMNS = QUERIES.lines().map(line -> line.split(" = "))
        .collect(Collectors.toMap(line -> line[0], line -> Arrays.stream(line[1].split(", ")).map(Column::parse).toList(), (a, _) -> a, LinkedHashMap::new));

    private static final int COMPLETED = 1;
    private static final int PENDING = 2;
    private static final int APPROVED = 3;

    private final Module _module = ModuleLoader.getInstance().getModule(ONPRC_EHRModule.class);
    private final Date _today = new Date();
    private final Date _yesterday = DateUtils.addDays(_today, -1);
    private final List<String> _filledQueries = new ArrayList<>();

    private Container _container;

    // --- Fixture ---

    @Before
    public void useQueryContainer()
    {
        _container = getSharedContainer("Queries", getStudyModule());
        if (getStudyService().getStudy(_container) == null)
        {
            createStudy();
            createQueries(List.of());
        }
    }

    @After
    public void emptyQueries()
    {
        _filledQueries.forEach(name -> saveQuery(name, List.of()));
    }

    private static StudyService getStudyService()
    {
        return Objects.requireNonNull(StudyService.get());
    }

    private static Module getStudyModule()
    {
        return ModuleLoader.getInstance().getModule(getStudyService().getStudyModuleClass());
    }

    private void createStudy()
    {
        getStudyService().createStudy(_container, getAdmin(), "Colony Alerts", TimepointType.CONTINUOUS, true, "Animal", "Animals", "Id");
    }

    /** Activates the EHR modules and replaces their queries, leaving out {@code datasets} */
    private void createQueries(List<String> datasets)
    {
        Module ehr = ModuleLoader.getInstance().getModule("EHR");
        activateModules(_container, ehr, _module, ModuleLoader.getInstance().getModule("ExtScheduler"));
        ehr.getModuleProperties().get("EHRStudyContainer").saveValue(getAdmin(), _container, _container.getPath());

        COLUMNS.keySet().stream().filter(name -> !datasets.contains(name)).forEach(name ->
            save(QueryService.get().createQueryDef(getAdmin(), _container, SchemaKey.fromParts(getSchema(name)), getShadowName(name)), name, List.of()));
        // The modules' metadata for these queries has its own lookups, which beat those of the saved query but not an override
        for (String query : List.of("demographics", "cases"))
        {
            if (!datasets.contains(STUDY + "." + query))
                saveMetadataOverride(query, getLookupMetadata(query, "NOT_IN_DB", COLUMNS.get(STUDY + "." + query)));
        }

        for (String query : List.of("study.testAnimals", "study.testDatasets"))
        {
            saveQuery(query, Stream.of(ID, ID_2, ID_3)
                .map(id -> COLUMNS.get(query).stream().collect(Collectors.toMap(Column::name, _ -> (Object)id))).toList());
        }
        saveQuery("study.testStates", List.of(
            Map.of("rowid", COMPLETED, "label", EHRService.QCSTATES.Completed.getLabel(), "PublicData", true),
            Map.of("rowid", PENDING, "label", EHRService.QCSTATES.RequestPending.getLabel(), "PublicData", false),
            Map.of("rowid", APPROVED, "label", EHRService.QCSTATES.RequestApproved.getLabel(), "PublicData", false)));
        saveQuery("study.testSpecies", List.of(Map.of("code", SPECIES, "common", "Rhesus"), Map.of("code", "Rhesus", "common", "Rhesus")));
        saveQuery("study.testGenders", List.of(Map.of("code", "p", "meaning", GENDER), Map.of("code", "u", "meaning", "Unknown")));
        saveQuery("study.testHousingTypes", List.of(Map.of("id", "1", "value", "Cage Location")));
        saveQuery("study.testRooms", List.of(Map.of("room", ROOM, "area", AREA, "housingType", "1")));
        saveQuery("study.testGroupNames", List.of(Map.of("rowid", 1, "name", GROUP, "majorityLocation", "1"), Map.of("rowid", 2)));
        saveQuery("study.testMajorityLocations", List.of(Map.of("rowid", "1", "majorityLocation", ROOM)));
    }

    private static String getSchema(String name)
    {
        return StringUtils.substringBefore(name, ".");
    }

    /** A module's query beats a saved one of the same name, unless their case differs: then the saved one wins the case-insensitive lookup */
    private static String getShadowName(String name)
    {
        return StringUtils.substringAfter(name, ".").toUpperCase();
    }

    @SafeVarargs
    private void fillQuery(String name, Map<String, Object>... rows)
    {
        _filledQueries.add(name);
        saveQuery(name, List.of(rows));
    }

    private void saveQuery(String name, List<Map<String, Object>> rows)
    {
        QueryDefinition def = QueryService.get().getQueryDef(getAdmin(), _container, getSchema(name), getShadowName(name));
        assertEquals("A module's query is in the way", getShadowName(name), def.getName());
        save(def, name, rows);
    }

    private void save(QueryDefinition def, String name, List<Map<String, Object>> rows)
    {
        List<Column> columns = COLUMNS.get(name);
        rows.forEach(row -> assertTrue(name + " " + row, columns.stream().map(Column::name).toList().containsAll(row.keySet())));

        String sql = (rows.isEmpty() ? List.of(Map.<String, Object>of()) : rows).stream()
            .map(row -> columns.stream().map(c -> literal(row.get(c.name()), c.type()) + " AS \"" + c.name() + "\"").collect(Collectors.joining(", ", "SELECT ", "")))
            .collect(Collectors.joining(" UNION ALL "));
        if (rows.isEmpty())
            sql = "SELECT * FROM (" + sql + ") x WHERE 1 = 0";

        def.setSql((PARAMETERS.containsKey(name) ? "PARAMETERS (" + PARAMETERS.get(name) + ") " : "") + sql);
        def.setMetadataXml(getLookupMetadata(def.getName(), "NOT_IN_DB", columns));
        def.save(getAdmin(), _container);
    }

    private void saveMetadataOverride(String table, String metadata)
    {
        UserSchema study = QueryService.get().getUserSchema(getAdmin(), _container, STUDY);
        assertNotNull(study);
        QueryDefinition def = QueryService.get().createQueryDefForTable(study, table);
        def.setMetadataXml(metadata);
        def.save(getAdmin(), _container);
    }

    private static String literal(@Nullable Object value, String type)
    {
        String s = value instanceof Date d ? new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(d) : value == null ? null : value.toString();
        return "CAST(" + (s == null ? "NULL" : "'" + s.replace("'", "''") + "'") + " AS " + type + ")";
    }

    private static String getLookupMetadata(String table, String type, List<Column> columns)
    {
        boolean isAnimalTable = "TESTANIMALS".equals(table);
        String lookups = columns.stream()
            .map(c -> !isAnimalTable && "Id".equals(c.name()) ? new Column(c.name(), c.type(), "testAnimals", "Id") : c)
            .filter(c -> c.lookupQuery() != null)
            .map(c -> "<column columnName=\"" + c.name() + "\"><fk><fkDbSchema>" + STUDY + "</fkDbSchema><fkTable>" + c.lookupQuery() + "</fkTable><fkColumnName>" + c.lookupColumn() + "</fkColumnName></fk></column>")
            .collect(Collectors.joining());
        return "<tables xmlns=\"http://labkey.org/data/xml\"><table tableName=\"" + table + "\" tableDbType=\"" + type + "\"><columns>" + lookups + "</columns></table></tables>";
    }

    private static final Map<String, Map<String, PropertyType>> DATASETS = Map.of(
        "demographics", Map.of("calculated_status", PropertyType.STRING, "species", PropertyType.STRING, "gender", PropertyType.STRING, "geographic_origin", PropertyType.STRING, "birth", PropertyType.DATE_TIME, "death", PropertyType.DATE_TIME),
        "deaths", Map.of("notAtCenter", PropertyType.BOOLEAN),
        "birth", Map.of("species", PropertyType.STRING, "gender", PropertyType.STRING, "geographic_origin", PropertyType.STRING, "remark", PropertyType.STRING));

    private record DatasetRow(String dataset, String id, Date date, Map<String, Object> values) {}

    /** ColonyAlerts and DataValidation query the storage tables of these datasets, so saved queries can't replace them */
    private void useDatasetContainer(String name, List<DatasetRow> rows) throws Exception
    {
        _container = getSharedContainer(name, getStudyModule());
        if (getStudyService().getStudy(_container) != null)
            return;

        createStudy();
        DataState state = new DataState();
        state.setLabel(EHRService.QCSTATES.Completed.getLabel());
        state.setPublicData(true);
        state.setContainer(_container);
        long completed = DataStateManager.getInstance().insertState(getAdmin(), state).getRowId();

        for (var dataset : DATASETS.entrySet())
        {
            int id = getStudyService().createDataset(_container, getAdmin(), dataset.getKey(), null, "demographics".equals(dataset.getKey())).getDatasetId();
            Dataset created = getStudyService().getDataset(_container, id);
            Domain domain = created.getDomain(true);
            assertNotNull(domain);
            dataset.getValue().forEach((field, type) -> {
                DomainProperty property = domain.addProperty();
                property.setName(field);
                property.setPropertyURI(domain.getTypeURI() + "#" + field);
                property.setRangeURI(type.getTypeUri());
            });
            domain.save(getAdmin());
        }

        for (DatasetRow row : rows)
        {
            Map<String, Object> values = new HashMap<>(row.values());
            values.put("Id", row.id());
            values.put("date", row.date());
            values.put("QCState", completed);
            TableInfo table = QueryUpdateServiceTestUtil.getTable(getAdmin(), _container, SchemaKey.fromParts(STUDY), row.dataset());
            QueryUpdateServiceTestUtil.insert(table, getAdmin(), _container, List.of(values));
        }

        // Last, so EHR's triggers don't run on the inserts above
        createQueries(List.of("study.demographics", "study.birth"));
        for (String dataset : DATASETS.keySet())
        {
            List<Column> lookups = new ArrayList<>(List.of(Column.parse("Id")));
            if ("demographics".equals(dataset))
                lookups.addAll(List.of(Column.parse("species>testSpecies.code"), Column.parse("gender>testGenders.code")));
            saveMetadataOverride(dataset, getLookupMetadata(dataset, "TABLE", lookups));
        }
    }

    private void useDatasetsWithProblems() throws Exception
    {
        Date birth = DateUtils.addDays(_today, -400);
        Map<String, Object> alive = Map.of("calculated_status", "Alive", "species", "Rhesus", "gender", "u", "geographic_origin", "India", "birth", birth);
        Map<String, Object> details = Map.of("species", "Cyno", "gender", "u", "geographic_origin", "India");
        useDatasetContainer("Problems", List.of(
            new DatasetRow("demographics", ID, birth, alive),
            new DatasetRow("demographics", ID_3, birth, alive),
            new DatasetRow("deaths", ID, _yesterday, Map.of()),
            new DatasetRow("deaths", ID_3, _yesterday, Map.of()),
            new DatasetRow("birth", ID, _yesterday, details),
            new DatasetRow("birth", ID_3, _yesterday, details)));
    }

    // --- Expected HTML ---

    private static final Pattern TAG = Pattern.compile("<(\\w+)((?:\\s*[\\w-]+\\s*=\\s*(?:\"[^\"]*\"|'[^']*'|[^\\s\"'>]+))+)\\s*/?>");
    private static final Pattern ATTRIBUTE = Pattern.compile("([\\w-]+)\\s*=\\s*(\"[^\"]*\"|'[^']*'|[^\\s\"'>]+)");

    /**
     * Removes only differences that don't render: attribute order and quoting, generated link ids, &lt;br /&gt;, the
     * encoding of &gt; and quotes, and whitespace at the edges of blocks and cells. It must leave a missing or doubled
     * encoding of &lt; or &amp; visible.
     */
    private static String normalize(String html)
    {
        String s = TAG.matcher(html).replaceAll(tag -> {
            TreeMap<String, String> attributes = new TreeMap<>();
            ATTRIBUTE.matcher(tag.group(2)).results().forEach(a -> attributes.put(a.group(1), StringUtils.strip(a.group(2), "\"'")));
            attributes.remove("id");
            return Matcher.quoteReplacement(attributes.entrySet().stream().map(a -> " " + a.getKey() + "=\"" + a.getValue() + "\"")
                .collect(Collectors.joining("", "<" + tag.group(1), ">")));
        });
        return s.replaceAll("<br ?/>", "<br>")
            .replaceAll("\\s+", " ")
            .replaceAll(" ?(</?(?:table|tr|td|p|br|hr)\\b[^>]*>) ?", "$1")
            .replaceAll("(<td[^>]*><b>) ", "$1")
            .replaceAll(" (</b></td>)", "$1")
            .replace("&gt;", ">").replace("&#039;", "'").replace("&quot;", "\"");
    }

    private static String enc(String value)
    {
        return normalize(PageFlowUtil.filter(value));
    }

    private String date(Date date)
    {
        return new SimpleDateFormat(LookAndFeelProperties.getInstance(_container).getDefaultDateFormat()).format(date);
    }

    private static String link(String text, ActionURL url)
    {
        return "<a href=\"" + PageFlowUtil.filter(url.getURIString()) + "\">" + PageFlowUtil.filter(text) + "</a>";
    }

    private String animalLink(String id)
    {
        return animalLink(id, id);
    }

    private String animalLink(String text, String id)
    {
        return link(text, new ActionURL("ehr", "participantView", _container).addParameter("participantId", id));
    }

    /** Cells without the enclosing row, because some of today's rows lack their opening tag */
    private static String cells(String... html)
    {
        return Arrays.stream(html).collect(Collectors.joining("</td><td>", "<td>", "</td>"));
    }

    private static String textCells(String... values)
    {
        return cells(Arrays.stream(values).map(PageFlowUtil::filter).toArray(String[]::new));
    }

    private static String header(String rowAttributes, String headers)
    {
        return "<tr" + rowAttributes + ">" + cells(headers.split("\\|")) + "</tr>";
    }

    private static String removeLinks(String body)
    {
        return body.replaceAll("</?a\\b[^>]*>", "");
    }

    private static final String COLLAPSED = "border-collapse: collapse;";
    private static final String TABLE = "<table border=\"1\" style=\"" + COLLAPSED + "\">";
    private static final String BOLD = " style=\"font-weight: bold;\"";

    private String getBody(Notification notification)
    {
        HtmlString html = notification.getHtmlBody(_container, getAdmin());
        assertNotNull(html);
        assertNoEncodedTags(html.toString());
        return normalize(html.toString());
    }

    private String verify(Notification notification, String... expected)
    {
        String body = getBody(notification);
        assertContains(body, Arrays.stream(expected).map(ColonyAlertsNotificationTestCase::normalize).toArray(String[]::new));
        assertFalse("Unencoded data in " + body, body.contains("<i>"));
        assertFalse("Data encoded twice in " + body, body.contains("&amp;lt;") || body.contains("&amp;amp;"));
        assertFalse("\"null\" in " + body, hasNullText(body));
        assertEquals("Relative link in " + body, StringUtils.countMatches(body, "href="),
            StringUtils.countMatches(body, "href=\"" + enc(AppProps.getInstance().getBaseServerUrl()) + "/"));
        return body;
    }

    private static boolean hasNullText(String body)
    {
        // URLs have filters like neqornull
        return Pattern.compile("\\bnull\\b").matcher(body.replaceAll("<[^>]*>", "|")).find();
    }

    /** @return The lines between {@code heading} and the next rule, without links. Used where the order isn't fixed. */
    private static TreeSet<String> getLines(String body, String heading)
    {
        assertContains(body, heading);
        String section = StringUtils.substringBefore(StringUtils.substringAfter(body, heading), "<hr>");
        return Arrays.stream(removeLinks(section).split("<br>")).map(String::trim).collect(Collectors.toCollection(TreeSet::new));
    }

    private static Map<String, Object> animal(String id, String status)
    {
        return Map.of("Id", id, "calculated_status", status, "species", "Rhesus");
    }

    private static Map<String, Object> with(Map<String, Object> row, Map<String, Object> changes)
    {
        Map<String, Object> copy = new HashMap<>(row);
        copy.putAll(changes);
        return copy;
    }

    // --- Values that were not encoded ---

    @Test
    public void testCagesWithoutDimensions()
    {
        fillQuery("ehr.missingCages", Map.of("room", ROOM, "cage", CAGE));
        verify(new ColonyMgmtNotification(_module),
            "<b>WARNING: The following cages have animals, but do not have known dimensions:</b><br>" + enc(ROOM) + "/" + enc(CAGE) + "<br><p><a ");
    }

    @Test
    public void testCagesWithoutColumn()
    {
        fillQuery("ehr_lookups.cagesMissingColumn", Map.of("cage", CAGE));
        verify(new ColonyMgmtNotification(_module),
            "<b>WARNING: The following cages do have have their row/column specified:</b><br>" + enc(CAGE) + "<br><p><a ");
    }

    @Test
    public void testNegativeAvailableCages()
    {
        fillQuery("ehr_lookups.roomUtilization", Map.of("room", ROOM, "CagesEmpty", -1), Map.of("room", "Full", "CagesEmpty", 0));
        verify(new ColonyAlertsLiteNotification(_module), "of a joined pair:</b><br>" + enc(ROOM) + "<br><p><a ");
    }

    @Test
    public void testRoomsWithoutRecord()
    {
        fillQuery("ehr.missingRooms", Map.of("room", ROOM));
        verify(new ColonyMgmtNotification(_module),
            "<b>WARNING: The following rooms have animals, but do not have a record in the rooms table:</b><br>" + enc(ROOM) + "<br><p><a ");
    }

    @Test
    public void testCageReview()
    {
        Map<String, Object> cage = Map.of("room", ROOM, "cage", CAGE);
        fillQuery("ehr_lookups.cageReview",
            with(cage, Map.of("sqFtStatus", "<i>Area</i> & 1\nArea 2", "heightStatus", "<i>Height</i> & 1\nHeight 2", "status", "ERROR")),
            Map.of("room", "Z", "sqFtStatus", "NOTE: skipped", "heightStatus", "Low", "status", "ERROR"),
            with(cage, Map.of("sqFtStatus", "<i>Soon</i> & 1", "status", "WARN")));
        String location = "Room: " + enc(ROOM) + " " + enc(CAGE) + ": ";
        verify(new ColonyMgmtNotification(_module),
            "(using The Guide), except for animals with height/weight exemption flags:</b><br>" +
                location + "&lt;i>Area&lt;/i> &amp; 1, Area 2<br>" + location + "&lt;i>Height&lt;/i> &amp; 1, Height 2<br>Room: Z: Low<br><p><a ",
            "to become too small when they turn 6 months:</b><br>" + location + "&lt;i>Soon&lt;/i> &amp; 1<br><p><a ");
    }

    @Test
    public void testAnimalsWithoutWeight()
    {
        fillQuery("study.demographics", animal(ID, "Alive"), animal(ID_2, "Alive"), animal(ID_3, "Dead"));
        fillQuery("study.testAges", Map.of("Id", ID, "AgeFriendly", TEXT));
        verify(new ColonyMgmtNotification(_module),
            "<b>WARNING: The following animals do not have a weight:</b><br>" + enc(ID) + " (Age: " + enc(TEXT) + ")<br>" + ID_2 + "<br><p><a ");
    }

    @Test
    public void testDeadAnimalsWithActiveHousing()
    {
        fillQuery("study.demographics", animal(ID, "Dead"));
        fillQuery("study.housing", Map.of("Id", ID));
        verify(new ColonyAlertsLiteNotification(_module),
            "<b>WARNING: There are 1 active housing records where the animal is not alive:</b><br>" + enc(ID) + "<br><p><a ");
    }

    @Test
    public void testLivingAnimalsWithoutHousing()
    {
        fillQuery("study.demographics", animal(ID, "Alive"));
        verify(new ColonyAlertsLiteNotification(_module),
            "<b>WARNING: There are 1 living animals without an active housing record:</b><br>" + enc(ID) + "<br><p><a ");
    }

    @Test
    public void testIncompleteBirths()
    {
        fillQuery("study.demographics", Map.of("Id", ID, "calculated_status", STATUS, "species", SPECIES, "gender", "p", "geographic_origin", ORIGIN), Map.of("Id", ID_2));
        Map<String, Object> birth = Map.of("Id", ID_2, "date", _yesterday, "qcstate", COMPLETED);
        fillQuery("study.birth", with(birth, Map.of("Id", ID, "remark", TEXT)), birth);
        ActionURL url = new ActionURL("ehr", "updateQuery", _container).addParameter("schemaName", STUDY).addParameter("query.queryName", "demographics");
        String birthDate = new SimpleDateFormat("yyyy-MM-dd").format(_yesterday);
        for (Notification n : List.of(new TMBNotification(_module), new ColonyMgmtNotification(_module)))
        {
            verify(n,
                "<b>WARNING: There are 2 finalized birth records within the past 30 days lacking information:</b><br><br>" +
                    TABLE + header("", "Id|Status|Birth Date|Remarks|Gender|Species|Geographic Origin"),
                "<tr><td>" + link(ID, url.clone().addParameter("query.Id~eq", ID)) + "</td>" + textCells(STATUS, birthDate, TEXT, GENDER, SPECIES, ORIGIN) + "</tr>",
                "<tr><td>" + link(ID_2, url.clone().addParameter("query.Id~eq", ID_2)) + "</td>" + textCells("Unknown", birthDate, "", "MISSING", "MISSING", "MISSING") + "</tr></table>");
        }
    }

    @Test
    public void testSurgeryCases()
    {
        fillQuery("study.demographics", animal(ID, "Alive"), animal(ID_2, "Alive"));
        fillQuery("study.testLocations", Map.of("Id", ID, "room", ROOM, "cage", CAGE));
        fillQuery("study.testGroups", Map.of("Id", ID, "groups", "<i>G1</i> & 1\nG2"));
        fillQuery("study.testCagemates", Map.of("id", "1", "roomAtOpen", "Old" + ROOM, "cageAtOpen", "Old" + CAGE, "cagematesAtOpen", "<i>M1</i> & 1\nM2", "cagemateCurrentLocations", "<i>L1</i> & 1\nL2"));
        Map<String, Object> closed = Map.of("Id", ID_2, "enddate", _yesterday, "category", "Surgery");
        fillQuery("study.cases", with(closed, Map.of("Id", ID, "cagematesAtOpen", "1")), closed);
        verify(new BehaviorNotification(_module),
            "The following surgery cases were closed in the past 48H:<br>" + TABLE + header("", "Id|Current Location|Location At Case Open|Cagemates At Open|Cagemate Current Location(s)|Active Groups"),
            "<tr>" + cells(enc(ID), enc(ROOM + " " + CAGE), enc("Old" + ROOM + " Old" + CAGE), "&lt;i>M1&lt;/i> &amp; 1<br>M2", "&lt;i>L1&lt;/i> &amp; 1<br>L2", "&lt;i>G1&lt;/i> &amp; 1<br>G2") + "</tr>",
            "<tr>" + textCells(ID_2, "", "", "", "", "") + "</tr>");
    }

    @Test
    public void testIncompleteRequestChargeTypes()
    {
        fillQuery("study.demographics", animal(ID, "Alive"));
        Map<String, Object> request = Map.of("Id", ID, "date", _today, "qcstate", APPROVED, "requestid", "1", "isAssignedToProtocolAtTime", "Y");
        Map<String, Object> charged = with(request, Map.of("chargetype", CHARGE_TYPE));
        fillQuery("study.blood", charged, charged, request);
        Notification notification = new RequestAdminNotification(_module);
        assertEquals(new TreeSet<>(List.of("Not Assigned: 1", enc(CHARGE_TYPE) + ": 2")),
            getLines(getBody(notification), "The following Blood Draw requests are scheduled for " + date(_today) + ", but have not been marked complete:<p>"));
        verify(notification, "There are no Injection requests scheduled for " + date(_today) + " that have not already been performed.");
    }

    @Test
    public void testUnapprovedRequestChargeTypes()
    {
        fillQuery("study.demographics", animal(ID, "Alive"));
        Map<String, Object> request = Map.of("Id", ID, "date", DateUtils.addDays(_today, 1), "qcstate", PENDING);
        fillQuery("study.drug", with(request, Map.of("chargetype", CHARGE_TYPE)), request);
        Notification notification = new RequestAdminNotification(_module);
        assertEquals(new TreeSet<>(List.of("Not Assigned: 1", enc(CHARGE_TYPE) + ": 1")),
            getLines(getBody(notification), "WARNING: The following 2 Injection requests that have not been approved or denied yet:<br><br>"));
        verify(notification);
    }

    @Test
    public void testClinicalRounds()
    {
        fillQuery("study.demographics", animal(ID, "Alive"), animal(ID_2, "Alive"));
        fillQuery("study.testLocations", Map.of("Id", ID, "room", ROOM, "cage", CAGE));
        fillQuery("study.testUsers", Map.of("id", "1", "DisplayName", VET));
        Map<String, Object> open = Map.of("Id", ID_2, "category", "Clinical", "isActive", true, "daysSinceLastRounds", 2);
        fillQuery("study.cases", open, with(open, Map.of("Id", ID, "assignedvet", "1", "allProblemCategories", TEXT)));
        verify(new ClinicalRoundsNotification(_module),
            "<b>WARNING: There are 2 active cases that do not have obs entered today.</b><br>" +
                TABLE + header(BOLD, "Room|Cage|Id|Assigned Vet|Problem(s)|Days Since Last Rounds"),
            "<tr>" + textCells(ROOM, CAGE, ID, VET, TEXT, "2") + "</tr>",
            "<tr>" + textCells("None", "", ID_2, "None", "None", "2") + "</tr>");
    }

    @Test
    public void testRoomProblems()
    {
        fillQuery("study.roomProblemSummary", Map.of("room", ROOM, "category", CATEGORY, "totalIds", 20, "totalIdWithProblems", 3, "pctWithProblem", 15.5));
        String body = verify(new ClinicalAlertsNotification(_module),
            TABLE + header(BOLD, "Room|Problem Category|Distinct Animals In Room|Distinct Animals With Problem|Percent With Problem") + "<tr>" + textCells(ROOM),
            "(>5.0% of animals, with at least 2 animals afflicted) in the past 7 days:</b><br>",
            "(>10.0% of animals, with at least 2 animals afflicted) in the past 30 days:</b><br>");
        assertEquals(body, 2, StringUtils.countMatches(removeLinks(body), "<tr>" + normalize(textCells(ROOM, CATEGORY, "20", "3", "15.5%")) + "</tr></table>"));
    }

    @Test
    public void testVetReview()
    {
        Date old = DateUtils.addDays(_today, -10);
        fillQuery("study.demographics_Vet_Assignment_Alert",
            Map.of("Id", ID, "calculated_status", STATUS, "earliestRemarkSinceReview", old, "lastVetReview", _yesterday, "assignedVet", VET),
            Map.of("Id", ID_2, "calculated_status", "Alive", "earliestRemarkSinceReview", old));
        ActionURL url = new ActionURL("query", "executeQuery", _container).addParameter("schemaName", STUDY).addParameter("queryName", "demographics").addParameter("query.viewName", "Vet Review");
        verify(new VetReviewNotification(_module),
            "<b>ALERT: The following animals that have remarks entered at least 7 days ago, but have not yet been reviewed.</b><br>" +
                TABLE + header("", "Id|Assigned Vet|Oldest Remark Needing Review|Last Vet Review|Status"),
            "<tr><td>" + link(ID, url.clone().addParameter("query.Id~eq", ID)) + "</td>" + textCells(VET, date(old), date(_yesterday), STATUS) + "</tr>",
            "<tr><td>" + link(ID_2, url.clone().addParameter("query.Id~eq", ID_2)) + "</td>" + textCells("NONE", date(old), "Never", "Alive") + "</tr></table><hr>",
            "<b>WARNING: There are 1 living animals that do not currently have an assigned vet.");
    }

    @Test
    public void testUnoccupiedRooms()
    {
        // The rooms table can't be replaced by a saved query
        TableInfo rooms = DbSchema.get("ehr_lookups", DbSchemaType.Module).getTable("rooms");
        try
        {
            for (String room : List.of(ROOM, "Occupied"))
                Table.insert(getAdmin(), rooms, new HashMap<>(Map.of("room", room, "building", BUILDING, "container", _container.getId())));
            fillQuery("ehr_lookups.roomUtilization", Map.of("room", ROOM, "TotalAnimals", 0), Map.of("room", "Occupied", "TotalAnimals", 1));
            fillQuery("study.SLAOccupiedLocations", Map.of("room", "SLA" + ROOM, "building", "SLA" + BUILDING), Map.of("room", "Occupied", "building", BUILDING, "Cage_Count", "1"));
            verify(new UnoccupiedRoomsNotification(_module),
                "<b>Unoccupied NHP Locations:</b><br>" + TABLE + header(BOLD, "Building|Room") + "<tr>" + textCells(BUILDING, ROOM) + "</tr></table>",
                "<b>Unoccupied SLA Locations:</b><br><br>" + TABLE + header(BOLD, "Building|Room") + "<tr>" + textCells("SLA" + BUILDING, "SLA" + ROOM) + "</tr></table>");
        }
        finally
        {
            // EHR has no container listener to delete these
            Table.delete(rooms, SimpleFilter.createContainerFilter(_container));
        }
    }

    private void verifyMismatch(String message) throws Exception
    {
        useDatasetsWithProblems();
        for (Notification n : List.of(new ColonyAlertsNotification(_module), new DataValidationNotification(_module)))
        {
            assertEquals(new TreeSet<>(List.of(enc(ID), enc(ID_3))), getLines(getBody(n), "<b>WARNING: There are 2 demographics records where the " + message + "</b><br>"));
            verify(n);
        }
    }

    @Test
    public void testDeathDateMismatch() throws Exception
    {
        verifyMismatch("death date does not match the death table.");
    }

    @Test
    public void testBirthDateMismatch() throws Exception
    {
        verifyMismatch("birth date does not match the birth table.");
    }

    @Test
    public void testBirthDetailsMismatch() throws Exception
    {
        verifyMismatch("species, gender or geographic origin listed in the birth table does not match the value listed in the birth table. This is a relatively minor issue not visible to any users, but should be investigated.");
    }

    @Test
    public void testAnimalsWithoutGender() throws Exception
    {
        useDatasetsWithProblems();
        fillQuery("study.testAges", Map.of("Id", ID, "ageInDays", 400));
        verify(new DataValidationNotification(_module),
            "over 30 days old, but do not have a known gender:</b><br>" + enc(ID) + "<br><p><a ");
    }

    @Test
    public void testLivingAnimalsBornDead() throws Exception
    {
        useDatasetsWithProblems();
        fillQuery("study.testBirths", Map.of("Id", ID, "birth_condition", "1"));
        fillQuery("study.testBirthConditions", Map.of("id", "1", "alive", false));
        verify(new DataValidationNotification(_module),
            "<b>WARNING: There are 1 animals listed as living, but have a birth type indicating they were born dead:</b><br>" + enc(ID) + "<br><p><a ");
    }

    // --- Nulls ---

    private record NullCase(Notification notification, String query, Map<String, Object> row, String expected) {}

    /** Every place that shows "null" is reported together */
    @Test
    public void testNullValues()
    {
        fillQuery("study.demographics", animal(ID_2, "Alive"), animal(ID_3, "Alive"));
        fillQuery("study.testLocations", Map.of("Id", ID_3, "cage", "C3"));
        fillQuery("study.testAges", Map.of("Id", ID_2, "ageInDays", 5), Map.of("Id", ID_3, "ageInDays", 5));
        fillQuery("study.testCagemates", Map.of("id", "1", "cageAtOpen", "C4"));

        Notification mgmt = new ColonyMgmtNotification(_module);
        List<String> failures = new ArrayList<>();
        for (NullCase test : List.of(
            new NullCase(mgmt, "ehr.missingCages", Map.of("cage", "C1"), "known dimensions:</b><br>/C1<br>"),
            new NullCase(mgmt, "ehr.missingCages", Map.of("room", "A1"), "known dimensions:</b><br>A1/<br>"),
            new NullCase(mgmt, "ehr_lookups.cagesMissingColumn", Map.of(), "row/column specified:</b><br><br>"),
            new NullCase(mgmt, "ehr_lookups.roomUtilization", Map.of("CagesEmpty", -1), "of a joined pair:</b><br><br>"),
            new NullCase(mgmt, "ehr.missingRooms", Map.of(), "in the rooms table:</b><br><br>"),
            new NullCase(mgmt, "ehr_lookups.cageReview", Map.of("sqFtStatus", "Small", "status", "ERROR"), "exemption flags:</b><br>: Small<br>"),
            new NullCase(mgmt, "study.housedInUnavailableCages", Map.of(), "> / . No record of this cage</a><br><hr>"),
            new NullCase(mgmt, "study.infantsSeparateFromMother", Map.of("Id", ID_2, "withMother", 0), ">R2 ()</a><br>"),
            new NullCase(mgmt, "study.infantsSeparateFromMother", Map.of("Id", ID_3, "withMother", 0), ">" + enc(ID_3) + " ( C3)</a><br>"),
            new NullCase(mgmt, "study.housingMixedViralStatus", Map.of("distinctStatuses", 2), ">:</a></td>"),
            new NullCase(mgmt, "study.animalGroupLocationSummary", Map.of("groupId", 2, "totalRooms", 2), ">:</a></td>"),
            new NullCase(new BehaviorNotification(_module), "study.cases", Map.of("Id", ID_3, "enddate", _yesterday, "category", "Surgery", "cagematesAtOpen", "1"), "<td>C3</td><td>C4</td>"),
            new NullCase(new VetReviewNotification(_module), "study.demographics_Vet_Assignment_Alert", Map.of("Id", ID_2, "earliestRemarkSinceReview", DateUtils.addDays(_today, -10)), "<td>Never</td><td></td></tr>")))
        {
            fillQuery(test.query(), test.row());
            String body = getBody(test.notification());
            // Blank parts may leave extra spaces
            assertTrue(body, hasNullText(body) || StringUtils.deleteWhitespace(body).contains(StringUtils.deleteWhitespace(test.expected())));
            if (hasNullText(body))
                failures.add(test.query() + " " + test.row() + " should show " + test.expected());
            saveQuery(test.query(), List.of());
        }
        assertTrue("\"null\" instead of a blank: " + StringUtils.join(failures, "; "), failures.isEmpty());
    }

    // --- Values and tables that were already encoded ---

    /** @param columns In display order */
    private record TableCase(Notification notification, String query, String tableStyle, String headerAttributes, String headers, String rowTag, String cellStyle, boolean boldId, String columns) {}

    private static final String GOLD = " bgcolor=\"#FFD700\"" + BOLD;
    private static final String GREEN = " bgcolor=\"#00FF7F\"" + BOLD;
    private static final String LEMON_ROW = "<tr bgcolor=\"#FFFACD\">";
    private static final String BLACK_BORDER = "border: 1px solid black;";

    private static final String FAST_HEADERS = "Id|Location|Start Date|End Date|Project|Procedure|Instructions|Remark|First Contact|Second Contact|Third Contact|Created By|Created|Lab Phone Num|Status";
    private static final String FAST_COLUMNS = "Id, location, date, enddate, project, procedurename, instructions, remark, FirstContact, SecondContact, ThirdContact, createdby, created, LabPhoneNum, status";
    private static final String PMIC_HEADERS = "Resource Id|Start Date|End Date|Name|Alias|Quantity|Comments|Color|Room|Bldg";
    private static final String PMIC_COLUMNS = "resourceid, startdate, enddate, name, alias, quantity, comments, color, room, bldg";
    private static final String ASSIGNMENT_HEADERS = "Id|Sex|Room|Cage|Species|Project|Protocol|Title|Project Investigator|Assign Date|Release Date|Projected Release Date|Assignment Type|Assign Condition|Projected Release Condition|Condition At Release";
    private static final String ASSIGNMENT_COLUMNS = "Id, Sex, Room, Cage, Species, project, Protocol, Title, ProjectInvestigator, AssignDate, ReleaseDate, ProjectedReleaseDate, assignmentType, assignCondition, projectedReleaseCondition, ConditionAtRelease";

    private String getCell(TableCase test, String column, @Nullable Object value)
    {
        boolean isLink = "Id".equals(column) && !(test.notification() instanceof USDAPainNotification);
        String html = switch (value)
        {
            case null -> "";
            case Date d -> new SimpleDateFormat("MM/dd/yyyy").format(d);
            default -> isLink ? animalLink(value.toString()) : PageFlowUtil.filter(value);
        };
        if (isLink && test.boldId())
            html = "<b>" + html + "</b>";
        return "<td" + (test.cellStyle().isEmpty() ? "" : " style=\"" + test.cellStyle() + "\"") + ">" + html;
    }

    /** A row of markup in every column and a row of nulls. The last cell's closing tag is left out because one table has stray tags there. */
    @Test
    public void testEncodedTables()
    {
        Notification behavior = new BehaviorNotification(_module);
        for (TableCase test : List.of(
            new TableCase(new AdminNotifications(_module), "onprc_ehr.MedsEndDateAlert", COLLAPSED + " " + BLACK_BORDER, GREEN,
                "Id|Begin Date|End Date|Frequency|Times|Charge To|Treatment|Volume|Concentration|Amount|Route|Ordered By|Remark|Reason|Modified By|Modified Date|Category|QCState|Task Id", "", BLACK_BORDER, true,
                "Id, date, enddate, frequency, treatmenttimes, project, code, volumewithunits, concentrationwithunits, amountwithunits, route, performedby, remark, reason, modifiedby, modified, category, qcstate, taskid"),
            new TableCase(new LongTermMedsNotification(_module), "onprc_ehr.SoonExpiringLongTermMeds", COLLAPSED, GREEN,
                "Id|Begin Date|End Date|Assigned Vet|Room|Frequency|Times|Treatment|Volume|Drug Conc|Amount|Route|Remark", "", "", false,
                "Id, date, enddate, AssignedVet, Room, frequency, treatmentTimes, Treatment, volume, concentration, amount, route, remark"),
            new TableCase(new PMICSchedulerNotification(_module), "extscheduler.PMIC_Scheduler_Daily", COLLAPSED, GOLD, PMIC_HEADERS, LEMON_ROW, "", false, PMIC_COLUMNS),
            new TableCase(new PMICSchedulerNotification(_module), "extscheduler.PMIC_Scheduler_Weekly", COLLAPSED, GREEN, PMIC_HEADERS, "<tr bgcolor=\"#CEF6CE\">", "", false, PMIC_COLUMNS),
            new TableCase(new PathAssignmentNotification(_module), "study.pathAssignmentData", COLLAPSED, GOLD,
                "Id|Sex|Age (Years, Rounded)|Center Project|Investigator|Title|Assign Date|Release Date|Projected Release Date|Projected Release Condition|Condition At Assignment|Condition At Release", LEMON_ROW, "", true,
                "Id, Sex, AgeInYearsRounded, project, Investigator, Title, date, enddate, projectedRelease, projectedReleaseCondition, assignCondition, releaseCondition"),
            new TableCase(new TreatmentAlertsFastsNotification(_module), "study.TreatmentSchedulePostOpFasts", COLLAPSED, GOLD, FAST_HEADERS, LEMON_ROW, "", true, FAST_COLUMNS),
            new TableCase(new TreatmentAlertsFastsNotificationSecondary(_module), "study.TreatmentSchedulePostOpFasts", COLLAPSED, GOLD, FAST_HEADERS, LEMON_ROW, "", true, FAST_COLUMNS),
            new TableCase(new USDAPainNotification(_module), "onprc_ehr.Procedures_Missing_PainLevels", COLLAPSED, GREEN, "Id|Center Project|Date|Procedure|USDA Categories", "", "", false, "Id, project, date, name, PainCategories"),
            new TableCase(new USDAPainNotification(_module), "onprc_ehr.NewProcedures_missing_PainLevels", COLLAPSED, GREEN, "Procedure Name|USDA Pain Categories|Category", "", "", false, "ProcedureName, USDAPainCategories, Category"),
            new TableCase(new VetReviewNotification(_module), "study.DVMAlertforAlopeciaCases", COLLAPSED, BOLD,
                "Id|Room|Cage|Alert Observation Date|Alopecia Score|Performed by|Entered Since Vet Review|Assigned Vet|Behavior Case Open Date|Vet Review Due Date", "", BLACK_BORDER, false,
                "Id, Room, Cage, AlertObservationDate, AlopeciaScore, performedby, enteredSincevetReview, AssignedVet, BehaviorCaseOpenDate, VetReviewDueDate"),
            new TableCase(behavior, "study.AssignmentsCreatedInPast1Day", COLLAPSED, GOLD, ASSIGNMENT_HEADERS, LEMON_ROW, "", true, ASSIGNMENT_COLUMNS),
            new TableCase(behavior, "study.AssignmentsReleasedInPast1Day", COLLAPSED + " " + BLACK_BORDER, GOLD, ASSIGNMENT_HEADERS, "<tr>", BLACK_BORDER, true, ASSIGNMENT_COLUMNS),
            new TableCase(behavior, "study.AlopeciaScoreMissingBehaviorCases", COLLAPSED + " " + BLACK_BORDER, GOLD,
                "Id|Species|Sex|Age(Years, Rounded)|Area|Room|Cage|Most Recent Alopecia Score|Date|Performed By", "<tr>", BLACK_BORDER, true,
                "Id, species, gender, ageinYearsRounded, area, room, cage, MostRecentAlopeciaScore, date, performedby"),
            new TableCase(new ColonyMgmtNotification(_module), "study.ParentageDamMismatch", COLLAPSED, " bgcolor=\"#FFFACD\"" + BOLD, "Id|Area|Genetic Dam|Observed Dam", "<tr>", "", true, "Id, area, geneticdam, observeddam")))
        {
            Map<String, Object> markup = new HashMap<>();
            for (Column column : COLUMNS.get(test.query()))
                markup.put(column.name(), "TIMESTAMP".equals(column.type()) ? _yesterday : "Id".equals(column.name()) ? ID : "<i>" + column.name() + "</i> & 1");
            Map<String, Object> blank = markup.containsKey("Id") ? Map.of("Id", ID_2) : Map.of();

            fillQuery(test.query(), markup, blank);
            Function<Map<String, Object>, String> row = values -> Arrays.stream(test.columns().split(", "))
                .map(column -> getCell(test, column, values.get(column))).collect(Collectors.joining("</td>", test.rowTag(), ""));
            verify(test.notification(),
                "<table border=\"1\" style=\"" + test.tableStyle() + "\">" + header(test.headerAttributes(), test.headers()),
                row.apply(markup),
                row.apply(blank));
            saveQuery(test.query(), List.of());
        }
    }

    @Test
    public void testHousingTransfers()
    {
        String[] columns = {"InDate", "Building", "Area", "Room", "Cage", "housingType", "housingCondition", "ReasonForMove", "Remark"};
        String[] values = Arrays.stream(columns).map(column -> "<i>" + column + "</i> & 1").toArray(String[]::new);
        Map<String, Object> row = new HashMap<>(Map.of("Id", ID, "TotalAnimals", 0, "ActiveClinicalTreatment", "Yes"));
        for (int i = 0; i < columns.length; i++)
            row.put(columns[i], values[i]);
        fillQuery("onprc_ehr.housing_transfers", row, with(row, Map.of("ActiveDiets", "Yes", "TotalAnimals", 3)), Map.of("Id", ID_2, "TotalAnimals", 0));
        String yellowRow = "<tr bgcolor=\"#FFFF00\">";
        verify(new HousingTransferNotification(_module),
            "<b>3 animal transfers were found in last 24 hours:</b>",
            TABLE + "<tr><td><b>LEGEND:</b></td></tr>" +
                yellowRow + "<td><b>Yellow row indicates animal transferred into an empty room.</b></td></tr>" +
                "<tr bgcolor=\"#00FFFF\"><td><b>Blue cell indicates animal has active Clinical treatments with no Diets.</b></td></tr>" +
                "<tr bgcolor=\"#FFA500\"><td><b>Orange cell indicates animal has active Clinical treatments including Diets (or) just Diets.</b></td></tr></table>",
            TABLE + header(GREEN, "Id|In Date|Building|Area|Room|Cage|Housing Type|Housing Condition|Reason For Move|Remark|Num animals before the transfer"),
            yellowRow + "<td style=\"background-color:#00FFFF\">" + animalLink(ID) + "</td>" + textCells(values) + "<td>0</td></tr>",
            "<td style=\"background-color:#FFA500\">" + animalLink(ID) + "</td>" + textCells(values) + "<td>3</td></tr>",
            yellowRow + "<td>" + animalLink(ID_2) + "</td>" + textCells("", "", "", "", "", "", "", "", "", "0") + "</tr>");
    }

    @Test
    public void testMultiLineSummaries()
    {
        String summary = "<i>SPF</i> & 1 (2)\nSPF 4\nSPF 9 (1)";
        String expected = "&lt;i>SPF&lt;/i> &amp; 1 (2)<br>SPF 4 / SPF 9 (1)";
        fillQuery("study.housingMixedViralStatus", Map.of("area", AREA, "room", ROOM, "viralStatuses", summary, "distinctStatuses", 2));
        fillQuery("study.animalGroupLocationSummary", Map.of("groupId", 1, "roomSummary", summary, "totalRooms", 2));
        String body = verify(new ColonyMgmtNotification(_module),
            "<b>WARNING: The following 1 room(s) have animals with mixed viral statuses.</b>",
            "<td style=\"vertical-align:top;\">" + enc(AREA) + "</td><td style=\"vertical-align:top;\"><a ",
            "<b>WARNING: There are 1 animal groups with members located in more than 1 room",
            "<td style=\"vertical-align:top;\">" + link(GROUP + ":", new ActionURL("ehr", "animalGroupDetails", _container).addParameter("groupId", 1)) + "</td>");
        assertContains(removeLinks(body),
            enc(ROOM) + ":</td><td>" + expected + "</td></tr></table>",
            enc(GROUP) + ":</td><td>" + expected + "</td></tr></table>");
    }

    @Test
    public void testHousingLinks()
    {
        fillQuery("study.demographics", animal(ID, "Alive"));
        fillQuery("study.testLocations", Map.of("Id", ID, "room", ROOM, "cage", CAGE));
        fillQuery("study.testAges", Map.of("Id", ID, "ageInDays", 5));
        // Otherwise this animal is in the list of those without a weight
        fillQuery("study.testWeights", Map.of("Id", ID, "MostRecentWeightDate", _today));
        fillQuery("study.infantsSeparateFromMother", Map.of("Id", ID, "withMother", 0));
        Map<String, Object> cage = Map.of("room", ROOM, "cage", CAGE);
        fillQuery("study.housedInUnavailableCages", cage, with(cage, Map.of("expectedCage", "<i>Other</i> & 1")));
        ActionURL url = new ActionURL("ehr", "cageDetails", _container).addParameter("room", ROOM);
        verify(new ColonyMgmtNotification(_module),
            "<br>" + link(ROOM + " / " + CAGE + ".  Expected cage: <i>Other</i> & 1", url) + "<br>",
            "<br>" + link(ROOM + " / " + CAGE + ".  No record of this cage", url) + "<br>",
            "<br><br>" + animalLink(ID + " (" + ROOM + " " + CAGE + ")", ID) + "<br><hr>");
    }

    @Test
    public void testBloodDrawsOverLimit()
    {
        fillQuery("study.demographics", animal(ID, "Alive"));
        fillQuery("study.testBlood", Map.of("id", "1", "availableBlood", -5.5));
        fillQuery("study.Blood Draws", Map.of("Id", ID, "date", _today, "qcstate", COMPLETED, "BloodRemaining", "1"));
        String body = verify(new ComplianceNotification(_module), "<b>WARNING: There are 1 blood draws within the past 21 day(s) exceeding the allowable volume.");
        assertContains(removeLinks(body), "</b><br><br>" + enc(ID) + ": 5.5 mL overdrawn on " + date(_today) + "<br><hr>");
    }

    @Test
    public void testGroupProblems()
    {
        fillQuery("study.animalGroupProblemSummary", Map.of("groupId", 1, "category", CATEGORY, "totalIds", 20, "totalIdWithProblems", 3, "pctWithProblem", 7.5));
        String body = verify(new ClinicalAlertsNotification(_module),
            "<b>WARNING: The following animal groups have a high incidence of clinical problems (>5.0% of animals) in the past 7 days:</b><br>",
            TABLE + header(BOLD, "Group|Majority Location|Problem Category|Distinct Animals In Group|Distinct Animals With Problem|Percent With Problem"));
        assertContains(removeLinks(body), "<tr>" + normalize(textCells(GROUP, ROOM, CATEGORY, "20", "3", "7.5%")) + "</tr></table>");
        assertFalse(body, body.contains("in the past 30 days"));
    }

    @Test
    public void testRoutineTestAreas()
    {
        fillQuery("study.demographics", animal(ID, "Alive"));
        fillQuery("study.testLocations", Map.of("Id", ID, "area", AREA, "room", ROOM));
        fillQuery("study.testAges", Map.of("Id", ID, "AgeInYears", 2.5));
        fillQuery("study.testWeights", Map.of("Id", ID, "DaysSinceWeight", 80));
        fillQuery("study.demographicsMostRecentTBDate", Map.of("Id", ID, "MonthsUntilDue", 0));
        fillQuery("study.demographicsPE", Map.of("Id", ID, "daysUntilNextExam", 0));
        String body = verify(new RoutineClinicalTestsNotification(_module),
            "This email contains a series of alerts and warnings about routine and preventative care due for the colony. It was run on: " + date(_today) + " at ",
            "ALERT: There are 1 animals due for TB testing, and are not excluded from serologic testing. <b><a ",
            "WARNING: There are 1 animals that will be due for TB testing within the next month",
            "ALERT: There are 1 animals over 1 yr. old due for Physical Exams. <b><a ",
            "WARNING: There are 1 animals over 1 yr. old that will be due for Physical Exams within the next 30 days.",
            "WARNING: There are 1 animals in cage locations and have not been weighed in the past 75 days: <b><a ");
        assertEquals(body, 5, StringUtils.countMatches(removeLinks(body), "Summary by area:<br><table><tr><td>" + enc(AREA) + ":</td><td>1</td></tr></table>"));
    }

    @Test
    public void testPairsAndTransfers()
    {
        Map<String, Object> pair = Map.of("Id", ID, "animalsInCage1", "<i>In</i> & 1", "room1", ROOM, "cage1", CAGE, "changeType", "<i>Change</i> & 1", "room2", "Old" + ROOM, "cage2", "Old" + CAGE, "pairObservations", TEXT);
        fillQuery("study.pairDifferences", pair, Map.of("Id", ID_2, "changeType", "New"), with(pair, Map.of("changeType", "Group Members Changed")));
        Map<String, Object> transfer = Map.of("Id", ID, "date", _yesterday, "room", ROOM);
        fillQuery("study.housing", transfer, transfer);
        ActionURL url = new ActionURL("query", "executeQuery", _container).addParameter("schemaName", STUDY).addParameter("queryName", "Housing").addParameter("query.date~dateeq", "-1d").addParameter("query.room~eq", ROOM);
        verify(new BehaviorNotification(_module),
            "<b>There are 2 animals with differences in pairing since the previous day.",
            TABLE + header(BOLD, "Id|Animals In Cage|Current Room|Current Cage|Change Type|Previous Room|Previous Cage|Pair Observations Entered On Date"),
            "<tr><td>" + animalLink(ID) + "</td>" + textCells("<i>In</i> & 1", ROOM, CAGE, "<i>Change</i> & 1", "Old" + ROOM, "Old" + CAGE, TEXT) + "</tr>",
            "<tr><td>" + animalLink(ID_2) + "</td>" + textCells("", "", "", "New", "", "", "") + "</tr>",
            "<b>Transfers yesterday:</b><br><br>The following transfers took place on " + date(_yesterday) + ". <a ",
            TABLE + header("", "Room|Total") + "<tr>" + cells(enc(ROOM), link("2", url)) + "</tr></table>");
    }

    @Test
    public void testHousingSummary()
    {
        // Another test may have saved today's values
        PropertyManager.getNormalStore().deletePropertySet(_container, BehaviorNotification.class.getName());
        fillQuery("study.housingPairingSummary", Map.of("category", CATEGORY, "totalAnimals", 5));
        BehaviorNotification notification = new BehaviorNotification(_module);
        String row = "<tr>" + normalize(textCells(CATEGORY, "5"));
        String body = verify(notification, "<b>Housing summary:</b><p>" + TABLE + header(BOLD, "Category|# Animals|Previous Value"));
        assertContains(removeLinks(body), row + "<td></td></tr></table>");

        body = verify(notification, TABLE + header(BOLD, "Category|# Animals|Previous Value (" + date(_today) + ")"));
        assertContains(removeLinks(body), row + "<td>5</td></tr></table>");
    }

    // --- Counts, titles and empty emails ---

    private record CountCase(Notification notification, String query, Map<String, Object> row, String expected) {}

    @Test
    public void testCounts()
    {
        fillQuery("study.demographics", animal(ID, "Dead"));
        Notification lite = new ColonyAlertsLiteNotification(_module);
        Notification mgmt = new ColonyMgmtNotification(_module);
        Notification behavior = new BehaviorNotification(_module);
        Notification dcm = new DCMNotesNotification(_module);
        Map<String, Object> id = Map.of("Id", ID);
        Map<String, Object> active = Map.of("Id", ID, "isActive", true);
        String dar = "Notes Pertaining to DAR";
        for (CountCase test : List.of(
            new CountCase(lite, "study.housingProblems", id, "<b>WARNING: There are 1 animals with multiple active housing records:</b><br><p><a "),
            new CountCase(lite, "study.assignment", active, "<b>WARNING: There are 1 active assignments for animals not currently at the center.</b>"),
            new CountCase(lite, "study.assignment", active, "<b>WARNING: There are 1 active assignments to a project without a valid protocol.</b>"),
            new CountCase(lite, "study.cases", Map.of("Id", ID, "isOpen", true), "<b>WARNING: There are 1 active cases or cases under review for animals"),
            new CountCase(lite, "study.flags", active, "<b>WARNING: There are 1 active flags for animals"),
            new CountCase(lite, "study.notes", active, "<b>WARNING: There are 1 active notes for animals"),
            new CountCase(lite, "study.Treatment Orders", active, "<b>WARNING: There are 1 active treatments for animals"),
            new CountCase(lite, "study.Problem List", active, "<b>WARNING: There are 1 unresolved problems for animals"),
            new CountCase(lite, "study.duplicateAssignments", id, "<b>WARNING: There are 1 animals double assigned to the same project.</b>"),
            new CountCase(lite, "study.HousingCheck", id, "<b>WARNING: There are 1 housing records since " + date(DateUtils.addYears(_today, -1)) + " that do not have a contiguous"),
            new CountCase(mgmt, "study.offspringWithMother", Map.of("Id", ID, "ageInDays", 300, "room", ROOM), "<b>WARNING: There are 1 offspring over 250 days old that are still in cage with their mother</b>"),
            new CountCase(mgmt, "study.parentsYoungerThanOffspring", id, "<b>WARNING: There are 1 parentage records where the parent is younger"),
            new CountCase(mgmt, "study.parentsWrongGenderOrSpecies", id, "<b>WARNING: There are 1 parentage records listed with the wrong gender or species.</b>"),
            new CountCase(new TMBNotification(_module), "study.Matings", Map.of("Id", ID, "daysElapsed", 33), "<b>WARNING: There are 1 matings that occurred 30-36 days ago</b>"),
            new CountCase(new TMBNotification(_module), "study.pregnantAnimals", id, "<b>Alert: There are 1 animals known to be pregnant"),
            new CountCase(new RequestAdminNotification(_module), "study.blood", Map.of("Id", ID, "date", _today), "<b>WARNING: There are 1 current or scheduled blood draws for animals"),
            new CountCase(new PregnantNHPChecks(_module), "study.pregnancyChecks", id, "There are 1 monkey(s) need pregnancy checks.<br>"),
            new CountCase(new PregnantNHPsGestationAlert(_module), "study.pregnancyGestationOverdue", Map.of("Id", ID, "thirty_days_pastGestation_date", _yesterday), "There are 1 pregnant animals 30 days past the gestation period.<br>"),
            new CountCase(new PMICServicesRequestNotification(_module), "study.PMIC_ServicesRequestAlert", Map.of("Id", ID, "date", _today), "<b>1 PMIC procedures found.</b>"),
            new CountCase(new BirthHousingMismatchNotification(_module), "study.BirthInitialHousingMismatch", id, "<b>WARNING: There are 1 Birth Id(s) found with mismatched initial locations.</b>"),
            new CountCase(new BSUNotesNotification(_module), "study.notes", Map.of("Id", ID, "actiondate", _today, "category", "BSU Notes"), "<b>WARNING: There are 1 BSU action items.</b>"),
            new CountCase(dcm, "study.Notes_WithLocation", Map.of("Id", ID, "actiondate", _today, "category", dar), "<b>WARNING: There are 1 DCM action items.</b>"),
            new CountCase(dcm, "study.Notes_WithLocation", Map.of("Id", ID, "date", _yesterday, "category", dar), "<b>There are 1 DCM notes entries added yesterday where \"Category = Notes pertaining to DAR\". </b>"),
            new CountCase(dcm, "study.Flags_WithLocation", Map.of("Id", ID, "date", _yesterday), "<b>There are 1 flags added yesterday. </b>"),
            new CountCase(behavior, "study.Notes_WithLocation", Map.of("Id", ID, "enddate", _yesterday, "category", dar), "<b>1 DCM notes entries removed yesterday where"),
            new CountCase(behavior, "study.Flags_WithLocation", Map.of("Id", ID, "enddate", _yesterday), "<b>1 flag(s) removed yesterday. </b>"),
            new CountCase(behavior, "study.notes", Map.of("Id", ID, "enddate", _today, "category", "BSU Notes"), "<b>There are 1 notes ending today.</b>"),
            new CountCase(behavior, "study.AssignmentsUnderTheAge", id, "<b>Animals under the age of 3 with an active assignment excluding the U42"),
            new CountCase(behavior, "study.AssignmentPoolUnderTheAge", id, "<b>Animals under the age of 3 with \"Assignment pool\" notes:</b><p>1 entries found. <a "),
            new CountCase(behavior, "study.AssignmentsStartingNext1to14Days", id, "<b>Assignments starting in the next 1-14 days:</b><p>1 entries found. <a "),
            new CountCase(behavior, "study.AssignmentsStartedPast1to7Days", id, "<b>Assignments started in the past 1-7 days:</b><p>1 entries found. <a "),
            new CountCase(behavior, "study.mostRecentObservationsBehavior", active, "There are 1 active behavior cases"),
            new CountCase(behavior, "study.pairingIdConflicts", id, "There are 1 pairing records with conflicting pairIds."),
            new CountCase(behavior, "study.demographicsDaysAlone", Map.of("Id", ID, "cagemates", 0, "daysAlone", 31), "There are 1 animals that have been single housed"),
            new CountCase(behavior, "study.pairingSeparations", id, "<b>There are 1 animals with temporary separations"),
            new CountCase(behavior, "onprc_ehr.NHP_Training_BehaviorAlert", id, "There are 1 entries found. <a ")))
        {
            fillQuery(test.query(), test.row());
            verify(test.notification(), test.expected());
            saveQuery(test.query(), List.of());
        }
    }

    private void verifyNoEmail(Notification notification) throws Exception
    {
        assertTrue(HtmlString.isEmpty(notification.getHtmlBody(_container, getAdmin())));
        assertNull(notification.createMessage(_container, getAdmin()));
    }

    private void verifyTitle(Notification notification, String title)
    {
        String body = verify(notification);
        assertTrue(body, body.startsWith(title + " It was run on: " + date(_today) + " at "));
    }

    @Test
    public void testLiteTitle() throws Exception
    {
        ColonyAlertsLiteNotification notification = new ColonyAlertsLiteNotification(_module);
        verifyNoEmail(notification);
        fillQuery("study.housingProblems", Map.of("Id", ID_2));
        verifyTitle(notification, "This email contains a series of automatic alerts about the colony.");
    }

    @Test
    public void testMgmtTitle()
    {
        // Sent even without alerts
        ColonyMgmtNotification notification = new ColonyMgmtNotification(_module);
        verifyTitle(notification, "This email contains a series of automatic alerts for colony management and husbandry.");
        verify(notification, "<b>Cage Size Review:</b><br><br>All cages are within size limits<br><hr>", "<b>Transfers yesterday:</b><br><br>No transfers took place yesterday<hr>");
    }

    @Test
    public void testDatasetNotificationTitles() throws Exception
    {
        useDatasetContainer("NoProblems", List.of());
        DataValidationNotification notification = new DataValidationNotification(_module);
        verifyNoEmail(notification);
        fillQuery("onprc_ehr.NewBirthTasks", Map.of("Id", ID_2));
        verifyTitle(notification, "This email contains a series of automatic alerts identifying problems in the EHR data.");
        verify(notification, "<b>WARNING: There are 1 new birth(s) found in last 7 days.</b><br>");

        verifyTitle(new ColonyAlertsNotification(_module), "This email contains a series of automatic alerts about the colony.");
    }
}
