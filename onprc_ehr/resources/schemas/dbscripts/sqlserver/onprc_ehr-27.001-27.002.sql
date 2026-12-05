create schema LIS;
GO


/*   List of Temp tables that needs to be re-created onto Labkey database from Labkey_Public

LIS.TempHarvestToPrime
LIS.TasksTemp
LIS.TasksTempMaster
LIS.TempChemResults
LIS.ClinPathRunsTemp
LIS.ClinPathRunsTempMaster
LIS.HematologyResultsTemp
LIS.HematologyResultsTempMaster
LIS.ChemResultsTemp
LIS.ChemResultsTempMaster
LIS.RequestTemp
LIS.HarvestSampleID
LIS.TestpanelLookup
dbo.ZZZ_HL7Data
dbo.ZZZ_Segment_obr_a
dbo.ZZZ_Segment_pid_a
dbo.ZZZ_Segment_ORC_a
 */


CREATE TABLE [LIS].[TempHarvestToPrime](
    [RowID] [int] IDENTITY(100,1) NOT NULL,
    [SessionID] [int] NOT NULL,
    [MessageID] [varchar](100) NULL,
    [StartDate] [smalldatetime] NULL
    ) ON [PRIMARY]
    GO

CREATE TABLE [LIS].[TasksTemp](
    [rowid] [int] IDENTITY(100,1) NOT NULL,
    [SessionID] [int] NULL,
    [taskid] [varchar](4000) NOT NULL,
    [description] [varchar](100) NULL,
    [title] [varchar](200) NULL,
    [qcstate] [smallint] NULL,
    [formtype] [varchar](200) NULL,
    [category] [varchar](200) NOT NULL,
    [container] [varchar](500) NOT NULL,
    [assignedto] [int] NULL,
    [created] [smalldatetime] NULL,
    [createdby] [smallint] NOT NULL,
    [modified] [datetime] NULL,
    [modifiedby] [smallint] NOT NULL,
    [TS] [timestamp] NOT NULL
    ) ON [PRIMARY]
    GO

CREATE TABLE [LIS].[TasksTempMaster](
    [rowid] [int] NOT NULL,
    [SessionID] [int] NULL,
    [taskid] [varchar](4000) NOT NULL,
    [description] [varchar](100) NULL,
    [title] [varchar](200) NULL,
    [qcstate] [smallint] NULL,
    [formtype] [varchar](200) NULL,
    [category] [varchar](200) NOT NULL,
    [container] [varchar](500) NOT NULL,
    [assignedto] [int] NULL,
    [created] [smalldatetime] NULL,
    [createdby] [smallint] NOT NULL,
    [modified] [datetime] NULL,
    [modifiedby] [smallint] NOT NULL
    ) ON [PRIMARY]
    GO

CREATE TABLE [LIS].[TempChemResults](
    [rowid] [int] IDENTITY(100,1) NOT NULL,
    [SessionID] [int] NULL,
    [MessageID] [varchar](100) NULL,
    [TestName] [varchar](100) NULL,
    [TestValue] [varchar](50) NULL,
    [TestUnits] [varchar](50) NULL,
    [labvalueRange] [varchar](50) NULL
    ) ON [PRIMARY]
    GO

CREATE TABLE [LIS].[ClinPathRunsTemp](
    [rowid] [int] IDENTITY(100,1) NOT NULL,
    [SessionID] [int] NULL,
    [description] [nvarchar](200) NULL,
    [type] [nvarchar](200) NULL,
    [taskid] [nvarchar](4000) NULL,
    [qcstate] [int] NULL,
    [participantid] [varchar](32) NULL,
    [date] [smalldatetime] NULL,
    [serviceRequested] [varchar](4000) NULL,
    [chargetype] [varchar](200) NULL,
    [objectid] [varchar](4000) NULL,
    [TechName] [varchar](100) NULL,
    [TechInitials] [varchar](50) NULL,
    [ProcessDate] [smalldatetime] NULL,
    [project] [int] NULL,
    [collectionMethod] [varchar](500) NULL,
    [method] [varchar](100) NULL,
    [tissue] [varchar](100) NULL,
    [createdBy] [smallint] NULL,
    [modifiedBy] [smallint] NULL,
    [formSort] [smallint] NULL,
    [remark] [varchar](200) NULL,
    [performedby] [varchar](200) NULL,
    [requestid] [varchar](4000) NULL,
    [TS] [timestamp] NOT NULL,
    [vet] [smallint] NULL
    ) ON [PRIMARY]
    GO

CREATE TABLE [LIS].[ClinPathRunsTempMaster](
    [rowid] [int] NOT NULL,
    [SessionID] [int] NULL,
    [description] [nvarchar](200) NULL,
    [type] [nvarchar](200) NULL,
    [taskid] [nvarchar](4000) NULL,
    [qcstate] [int] NULL,
    [participantid] [varchar](32) NULL,
    [date] [smalldatetime] NULL,
    [serviceRequested] [varchar](4000) NULL,
    [chargetype] [varchar](200) NULL,
    [objectid] [varchar](4000) NULL,
    [TechName] [varchar](100) NULL,
    [TechInitials] [varchar](50) NULL,
    [ProcessDate] [smalldatetime] NULL,
    [project] [int] NULL,
    [collectionMethod] [varchar](500) NULL,
    [method] [varchar](100) NULL,
    [tissue] [varchar](100) NULL,
    [createdBy] [smallint] NULL,
    [modifiedBy] [smallint] NULL,
    [formSort] [smallint] NULL,
    [remark] [varchar](200) NULL,
    [vet] [smallint] NULL
    ) ON [PRIMARY]
    GO


CREATE TABLE [LIS].[HematologyResultsTemp](
    [rowid] [int] IDENTITY(100,1) NOT NULL,
    [SessionID] [int] NULL,
    [description] [varchar](200) NULL,
    [taskid] [nvarchar](4000) NULL,
    [runid] [nvarchar](4000) NULL,
    [qcstate] [int] NULL,
    [participantid] [nvarchar](32) NULL,
    [date] [datetime] NULL,
    [testid] [nvarchar](4000) NULL,
    [result] [float] NULL,
    [units] [nvarchar](4000) NULL,
    [performedby] [nvarchar](4000) NULL,
    [createdBy] [smallint] NULL,
    [modifiedBy] [smallint] NULL,
    [Processdate] [smalldatetime] NULL,
    [objectid] [varchar](4000) NULL,
    [formSort] [int] NULL,
    [qualResult] [nvarchar](50) NULL,
    [labvalueRange] [varchar](100) NULL,
    [TS] [timestamp] NOT NULL
    ) ON [PRIMARY]
    GO


CREATE TABLE [LIS].[HematologyResultsTempMaster](
    [rowid] [int] NOT NULL,
    [SessionID] [int] NULL,
    [description] [varchar](200) NULL,
    [taskid] [nvarchar](4000) NULL,
    [runid] [nvarchar](4000) NULL,
    [qcstate] [int] NULL,
    [participantid] [nvarchar](32) NULL,
    [date] [datetime] NULL,
    [testid] [nvarchar](4000) NULL,
    [result] [float] NULL,
    [units] [nvarchar](4000) NULL,
    [performedby] [nvarchar](4000) NULL,
    [createdBy] [smallint] NULL,
    [modifiedBy] [smallint] NULL,
    [Processdate] [smalldatetime] NULL,
    [objectid] [varchar](4000) NULL,
    [formSort] [int] NULL,
    [qualResult] [nvarchar](50) NULL,
    [labvalueRange] [varchar](100) NULL
    ) ON [PRIMARY]
    GO



CREATE TABLE [LIS].[ChemResultsTemp](
    [rowid] [int] IDENTITY(100,1) NOT NULL,
    [SessionID] [int] NULL,
    [description] [varchar](200) NULL,
    [taskid] [nvarchar](4000) NULL,
    [runid] [nvarchar](4000) NULL,
    [qcstate] [int] NULL,
    [participantid] [nvarchar](32) NULL,
    [date] [datetime] NULL,
    [testid] [nvarchar](4000) NULL,
    [result] [float] NULL,
    [units] [nvarchar](4000) NULL,
    [performedby] [nvarchar](4000) NULL,
    [createdBy] [smallint] NULL,
    [modifiedBy] [smallint] NULL,
    [Processdate] [smalldatetime] NULL,
    [objectid] [varchar](4000) NULL,
    [formSort] [int] NULL,
    [qualResult] [nvarchar](100) NULL,
    [labvalueRange] [varchar](50) NULL,
    [TS] [timestamp] NOT NULL
    ) ON [PRIMARY]
    GO

CREATE TABLE [LIS].[ChemResultsTempMaster](
    [rowid] [int] NOT NULL,
    [SessionID] [int] NULL,
    [description] [varchar](200) NULL,
    [taskid] [nvarchar](4000) NULL,
    [runid] [nvarchar](4000) NULL,
    [qcstate] [int] NULL,
    [participantid] [nvarchar](32) NULL,
    [date] [datetime] NULL,
    [testid] [nvarchar](4000) NULL,
    [result] [float] NULL,
    [units] [nvarchar](4000) NULL,
    [performedby] [nvarchar](4000) NULL,
    [createdBy] [smallint] NULL,
    [modifiedBy] [smallint] NULL,
    [Processdate] [smalldatetime] NULL,
    [objectid] [varchar](4000) NULL,
    [formSort] [int] NULL,
    [qualResult] [nvarchar](100) NULL,
    [labvalueRange] [varchar](50) NULL
    ) ON [PRIMARY]
    GO


CREATE TABLE [LIS].[RequestTemp](
    [rowid] [int] IDENTITY(100,1) NOT NULL,
    [SessionID] [int] NULL,
    [requestid] [varchar](4000) NOT NULL,
    [description] [varchar](100) NULL,
    [title] [varchar](200) NULL,
    [qcstate] [smallint] NULL,
    [formtype] [varchar](200) NULL,
    [container] [varchar](500) NOT NULL,
    [created] [smalldatetime] NULL,
    [createdby] [smallint] NOT NULL,
    [modified] [datetime] NULL,
    [modifiedby] [smallint] NOT NULL,
    [priority] [varchar](100) NULL,
    [notify1] [smallint] NOT NULL,
    [sendemail] [smallint] NOT NULL
    ) ON [PRIMARY]
    GO


CREATE TABLE [LIS].[HarvestSampleID](
    [sampleId] [int] IDENTITY(6000000,1) NOT NULL,
    [recordobjectID] [nvarchar](4000) NULL,
    [requestID] [nvarchar](4000) NULL,
    [Createddate] [smalldatetime] NULL,
    PRIMARY KEY CLUSTERED
(
[sampleId] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
    ) ON [PRIMARY]
    GO



CREATE TABLE [LIS].[TestpanelLookup](
    [rowid] [int] IDENTITY(100,1) NOT NULL,
    [Category] [varchar](400) NULL,
    [TestPanelName] [varchar](200) NULL,
    [TestPanelAbbrev] [varchar](100) NULL,
    [PrimeAbbrev] [varchar](100) NULL,
    [SortOrder] [smallint] NULL,
    [StartDate] [smalldatetime] NULL,
    CONSTRAINT [PK_TestpanelLookup] PRIMARY KEY CLUSTERED
(
[rowid] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
    ) ON [PRIMARY]
    GO


CREATE TABLE [dbo].[ZZZ_HL7Data](
    [MessageID] [varchar](50) NOT NULL,
    [VendorName] [varchar](50) NOT NULL,
    [VendorVersion] [varchar](25) NOT NULL,
    [MsgControl] [varchar](50) NOT NULL,
    [PartnerAPP] [varchar](128) NOT NULL,
    [DateLoaded] [datetime] NULL,
    [LastLoaded] [datetime] NULL,
    [LoadCount] [int] NULL,
    [MsgType] [varchar](20) NOT NULL,
    [MsgEvent] [varchar](20) NULL,
    [Outbound] [int] NOT NULL,
    [Inbound] [int] NOT NULL,
    [Processed] [int] NOT NULL,
    [Warnings] [int] NULL,
    [Loaded] [int] NOT NULL,
    [SchemaLoaded] [int] NOT NULL,
    [StatusMessage] [varchar](1024) NULL,
    [ArchiveID] [varchar](50) NULL,
    [HL7Format] [int] NULL,
    [SegmentCount] [int] NULL,
    [MessageSize] [int] NULL,
    [HL7Message] [varchar](max) NULL,
    PRIMARY KEY CLUSTERED
(
[MessageID] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
    ) ON [PRIMARY] TEXTIMAGE_ON [PRIMARY]
    GO

ALTER TABLE [dbo].[ZZZ_HL7Data] ADD  DEFAULT (getdate()) FOR [DateLoaded]
    GO

ALTER TABLE [dbo].[ZZZ_HL7Data] ADD  DEFAULT (getdate()) FOR [LastLoaded]
    GO

ALTER TABLE [dbo].[ZZZ_HL7Data] ADD  DEFAULT ((1)) FOR [LoadCount]
    GO

ALTER TABLE [dbo].[ZZZ_HL7Data] ADD  DEFAULT ((0)) FOR [Outbound]
    GO

ALTER TABLE [dbo].[ZZZ_HL7Data] ADD  DEFAULT ((0)) FOR [Inbound]
    GO

ALTER TABLE [dbo].[ZZZ_HL7Data] ADD  DEFAULT ((0)) FOR [Processed]
    GO

ALTER TABLE [dbo].[ZZZ_HL7Data] ADD  DEFAULT ((0)) FOR [Warnings]
    GO

ALTER TABLE [dbo].[ZZZ_HL7Data] ADD  DEFAULT ((0)) FOR [Loaded]
    GO

ALTER TABLE [dbo].[ZZZ_HL7Data] ADD  DEFAULT ((0)) FOR [SchemaLoaded]
    GO

ALTER TABLE [dbo].[ZZZ_HL7Data] ADD  DEFAULT ((0)) FOR [HL7Format]
    GO

ALTER TABLE [dbo].[ZZZ_HL7Data] ADD  DEFAULT ((1)) FOR [SegmentCount]
    GO

ALTER TABLE [dbo].[ZZZ_HL7Data] ADD  DEFAULT ((0)) FOR [MessageSize]
    GO

CREATE TABLE [dbo].[ZZZ_Segment_OBR_A](
    [MessageID] [varchar](50) NOT NULL,
    [IDX] [int] NOT NULL,
    [OBR_F1_C0] [varchar](max) NULL,
    [OBR_F1_C1] [varchar](20) NULL,
    [OBR_F2_C0] [varchar](max) NULL,
    [OBR_F2_C1] [varchar](22) NULL,
    [OBR_F2_C2] [varchar](22) NULL,
    [OBR_F2_C3] [varchar](22) NULL,
    [OBR_F2_C4] [varchar](22) NULL,
    [OBR_F3_C0] [varchar](max) NULL,
    [OBR_F3_C1] [varchar](22) NULL,
    [OBR_F3_C2] [varchar](22) NULL,
    [OBR_F3_C3] [varchar](22) NULL,
    [OBR_F3_C4] [varchar](22) NULL,
    [OBR_F4_C0] [varchar](max) NULL,
    [OBR_F4_C1] [varchar](50) NULL,
    [OBR_F4_C2] [varchar](50) NULL,
    [OBR_F4_C3] [varchar](50) NULL,
    [OBR_F4_C4] [varchar](50) NULL,
    [OBR_F4_C5] [varchar](50) NULL,
    [OBR_F4_C6] [varchar](50) NULL,
    [OBR_F5_C0] [varchar](max) NULL,
    [OBR_F5_C1] [varchar](20) NULL,
    [OBR_F6_C0] [varchar](max) NULL,
    [OBR_F6_C1] [varchar](26) NULL,
    [OBR_F6_C2] [varchar](26) NULL,
    [OBR_F7_C0] [varchar](max) NULL,
    [OBR_F7_C1] [varchar](26) NULL,
    [OBR_F7_C2] [varchar](26) NULL,
    [OBR_F8_C0] [varchar](max) NULL,
    [OBR_F8_C1] [varchar](26) NULL,
    [OBR_F8_C2] [varchar](26) NULL,
    [OBR_F9_C0] [varchar](max) NULL,
    [OBR_F9_C1] [varchar](20) NULL,
    [OBR_F9_C2] [varchar](20) NULL,
    [OBR_F10_C0] [varchar](max) NULL,
    [OBR_F10_C1] [varchar](50) NULL,
    [OBR_F10_C2] [varchar](50) NULL,
    [OBR_F10_C3] [varchar](50) NULL,
    [OBR_F10_C4] [varchar](50) NULL,
    [OBR_F10_C5] [varchar](50) NULL,
    [OBR_F10_C6] [varchar](50) NULL,
    [OBR_F10_C7] [varchar](50) NULL,
    [OBR_F11_C0] [varchar](max) NULL,
    [OBR_F11_C1] [varchar](20) NULL,
    [OBR_F12_C0] [varchar](max) NULL,
    [OBR_F12_C1] [varchar](50) NULL,
    [OBR_F12_C2] [varchar](50) NULL,
    [OBR_F12_C3] [varchar](50) NULL,
    [OBR_F12_C4] [varchar](50) NULL,
    [OBR_F12_C5] [varchar](50) NULL,
    [OBR_F12_C6] [varchar](50) NULL,
    [OBR_F13_C0] [varchar](max) NULL,
    [OBR_F13_C1] [varchar](300) NULL,
    [OBR_F14_C0] [varchar](max) NULL,
    [OBR_F14_C1] [varchar](26) NULL,
    [OBR_F14_C2] [varchar](26) NULL,
    [OBR_F15_C0] [varchar](max) NULL,
    [OBR_F15_C1] [varchar](50) NULL,
    [OBR_F15_C2] [varchar](50) NULL,
    [OBR_F15_C3] [varchar](50) NULL,
    [OBR_F15_C4] [varchar](50) NULL,
    [OBR_F16_C0] [varchar](max) NULL,
    [OBR_F16_C1] [varchar](50) NULL,
    [OBR_F16_C2] [varchar](50) NULL,
    [OBR_F16_C3] [varchar](50) NULL,
    [OBR_F16_C4] [varchar](50) NULL,
    [OBR_F16_C5] [varchar](50) NULL,
    [OBR_F16_C6] [varchar](50) NULL,
    [OBR_F16_C7] [varchar](50) NULL,
    [OBR_F17_C0] [varchar](max) NULL,
    [OBR_F17_C1] [varchar](30) NULL,
    [OBR_F17_C2] [varchar](30) NULL,
    [OBR_F17_C3] [varchar](30) NULL,
    [OBR_F17_C4] [varchar](30) NULL,
    [OBR_F17_C5] [varchar](30) NULL,
    [OBR_F17_C6] [varchar](30) NULL,
    [OBR_F17_C7] [varchar](30) NULL,
    [OBR_F17_C8] [varchar](30) NULL,
    [OBR_F18_C0] [varchar](max) NULL,
    [OBR_F18_C1] [varchar](60) NULL,
    [OBR_F19_C0] [varchar](max) NULL,
    [OBR_F19_C1] [varchar](60) NULL,
    [OBR_F20_C0] [varchar](max) NULL,
    [OBR_F20_C1] [varchar](60) NULL,
    [OBR_F21_C0] [varchar](max) NULL,
    [OBR_F21_C1] [varchar](60) NULL,
    [OBR_F22_C0] [varchar](max) NULL,
    [OBR_F22_C1] [varchar](26) NULL,
    [OBR_F22_C2] [varchar](26) NULL,
    [OBR_F23_C0] [varchar](max) NULL,
    [OBR_F23_C1] [varchar](50) NULL,
    [OBR_F23_C2] [varchar](50) NULL,
    [OBR_F23_C3] [varchar](50) NULL,
    [OBR_F23_C4] [varchar](50) NULL,
    [OBR_F24_C0] [varchar](max) NULL,
    [OBR_F24_C1] [varchar](20) NULL,
    [OBR_F25_C0] [varchar](max) NULL,
    [OBR_F25_C1] [varchar](20) NULL,
    [OBR_F26_C0] [varchar](max) NULL,
    [OBR_F26_C1] [varchar](50) NULL,
    [OBR_F26_C2] [varchar](50) NULL,
    [OBR_F26_C3] [varchar](50) NULL,
    [OBR_F26_C4] [varchar](50) NULL,
    [OBR_F27_C0] [varchar](max) NULL,
    [OBR_F27_C1] [varchar](40) NULL,
    [OBR_F27_C2] [varchar](40) NULL,
    [OBR_F27_C3] [varchar](40) NULL,
    [OBR_F27_C4] [varchar](30) NULL,
    [OBR_F27_C5] [varchar](30) NULL,
    [OBR_F27_C6] [varchar](30) NULL,
    [OBR_F27_C7] [varchar](30) NULL,
    [OBR_F27_C8] [varchar](max) NULL,
    [OBR_F27_C9] [varchar](30) NULL,
    [OBR_F28_C0] [varchar](max) NULL,
    [OBR_F28_C1] [varchar](50) NULL,
    [OBR_F28_C2] [varchar](50) NULL,
    [OBR_F28_C3] [varchar](50) NULL,
    [OBR_F28_C4] [varchar](50) NULL,
    [OBR_F28_C5] [varchar](50) NULL,
    [OBR_F28_C6] [varchar](50) NULL,
    [OBR_F28_C7] [varchar](50) NULL,
    [OBR_F29_C0] [varchar](max) NULL,
    [OBR_F29_C1] [varchar](50) NULL,
    [OBR_F29_C2] [varchar](50) NULL,
    [OBR_F29_C3] [varchar](50) NULL,
    [OBR_F29_C4] [varchar](50) NULL,
    [OBR_F30_C0] [varchar](max) NULL,
    [OBR_F30_C1] [varchar](20) NULL,
    [OBR_F31_C0] [varchar](max) NULL,
    [OBR_F31_C1] [varchar](50) NULL,
    [OBR_F31_C2] [varchar](50) NULL,
    [OBR_F31_C3] [varchar](50) NULL,
    [OBR_F31_C4] [varchar](50) NULL,
    [OBR_F31_C5] [varchar](50) NULL,
    [OBR_F31_C6] [varchar](50) NULL,
    [OBR_F32_C0] [varchar](max) NULL,
    [OBR_F32_C1] [varchar](50) NULL,
    [OBR_F32_C2] [varchar](50) NULL,
    [OBR_F32_C3] [varchar](50) NULL,
    [OBR_F32_C4] [varchar](50) NULL,
    [OBR_F33_C0] [varchar](max) NULL,
    [OBR_F33_C1] [varchar](50) NULL,
    [OBR_F33_C2] [varchar](50) NULL,
    [OBR_F33_C3] [varchar](50) NULL,
    [OBR_F33_C4] [varchar](50) NULL,
    [OBR_F34_C0] [varchar](max) NULL,
    [OBR_F34_C1] [varchar](50) NULL,
    [OBR_F34_C2] [varchar](50) NULL,
    [OBR_F34_C3] [varchar](50) NULL,
    [OBR_F34_C4] [varchar](50) NULL,
    [OBR_F35_C0] [varchar](max) NULL,
    [OBR_F35_C1] [varchar](50) NULL,
    [OBR_F35_C2] [varchar](50) NULL,
    [OBR_F35_C3] [varchar](50) NULL,
    [OBR_F35_C4] [varchar](50) NULL,
    [OBR_F36_C0] [varchar](max) NULL,
    [OBR_F36_C1] [varchar](26) NULL,
    [OBR_F36_C2] [varchar](26) NULL,
    [OBR_F37_C0] [varchar](max) NULL,
    [OBR_F37_C1] [varchar](20) NULL,
    [OBR_F38_C0] [varchar](max) NULL,
    [OBR_F38_C1] [varchar](50) NULL,
    [OBR_F38_C2] [varchar](50) NULL,
    [OBR_F38_C3] [varchar](50) NULL,
    [OBR_F38_C4] [varchar](50) NULL,
    [OBR_F38_C5] [varchar](50) NULL,
    [OBR_F38_C6] [varchar](50) NULL,
    [OBR_F39_C0] [varchar](max) NULL,
    [OBR_F39_C1] [varchar](50) NULL,
    [OBR_F39_C2] [varchar](50) NULL,
    [OBR_F39_C3] [varchar](50) NULL,
    [OBR_F39_C4] [varchar](50) NULL,
    [OBR_F39_C5] [varchar](50) NULL,
    [OBR_F39_C6] [varchar](50) NULL,
    [OBR_F40_C0] [varchar](max) NULL,
    [OBR_F40_C1] [varchar](50) NULL,
    [OBR_F40_C2] [varchar](50) NULL,
    [OBR_F40_C3] [varchar](50) NULL,
    [OBR_F40_C4] [varchar](50) NULL,
    [OBR_F40_C5] [varchar](50) NULL,
    [OBR_F40_C6] [varchar](50) NULL
    ) ON [PRIMARY] TEXTIMAGE_ON [PRIMARY]
    GO




CREATE TABLE [dbo].[ZZZ_Segment_PID_A](
    [MessageID] [varchar](50) NOT NULL,
    [IDX] [int] NOT NULL,
    [PID_F1_C0] [varchar](max) NULL,
    [PID_F1_C1] [varchar](20) NULL,
    [PID_F2_C0] [varchar](max) NULL,
    [PID_F2_C1] [varchar](20) NULL,
    [PID_F2_C2] [varchar](20) NULL,
    [PID_F2_C3] [varchar](20) NULL,
    [PID_F2_C4] [varchar](20) NULL,
    [PID_F2_C5] [varchar](20) NULL,
    [PID_F2_C6] [varchar](20) NULL,
    [PID_F3_C0] [varchar](max) NULL,
    [PID_F3_C1] [varchar](20) NULL,
    [PID_F3_C2] [varchar](20) NULL,
    [PID_F3_C3] [varchar](20) NULL,
    [PID_F3_C4] [varchar](20) NULL,
    [PID_F3_C5] [varchar](20) NULL,
    [PID_F3_C6] [varchar](20) NULL,
    [PID_F4_C0] [varchar](max) NULL,
    [PID_F4_C1] [varchar](20) NULL,
    [PID_F4_C2] [varchar](20) NULL,
    [PID_F4_C3] [varchar](20) NULL,
    [PID_F4_C4] [varchar](20) NULL,
    [PID_F4_C5] [varchar](20) NULL,
    [PID_F4_C6] [varchar](20) NULL,
    [PID_F5_C0] [varchar](max) NULL,
    [PID_F5_C1] [varchar](50) NULL,
    [PID_F5_C2] [varchar](50) NULL,
    [PID_F5_C3] [varchar](50) NULL,
    [PID_F5_C4] [varchar](50) NULL,
    [PID_F5_C5] [varchar](50) NULL,
    [PID_F5_C6] [varchar](50) NULL,
    [PID_F5_C7] [varchar](30) NULL,
    [PID_F6_C0] [varchar](max) NULL,
    [PID_F6_C1] [varchar](50) NULL,
    [PID_F6_C2] [varchar](50) NULL,
    [PID_F6_C3] [varchar](50) NULL,
    [PID_F6_C4] [varchar](50) NULL,
    [PID_F6_C5] [varchar](50) NULL,
    [PID_F6_C6] [varchar](50) NULL,
    [PID_F6_C7] [varchar](30) NULL,
    [PID_F7_C0] [varchar](max) NULL,
    [PID_F7_C1] [varchar](26) NULL,
    [PID_F7_C2] [varchar](26) NULL,
    [PID_F8_C0] [varchar](max) NULL,
    [PID_F8_C1] [varchar](20) NULL,
    [PID_F9_C0] [varchar](max) NULL,
    [PID_F9_C1] [varchar](50) NULL,
    [PID_F9_C2] [varchar](50) NULL,
    [PID_F9_C3] [varchar](50) NULL,
    [PID_F9_C4] [varchar](50) NULL,
    [PID_F9_C5] [varchar](50) NULL,
    [PID_F9_C6] [varchar](50) NULL,
    [PID_F9_C7] [varchar](30) NULL,
    [PID_F10_C0] [varchar](max) NULL,
    [PID_F10_C1] [varchar](50) NULL,
    [PID_F10_C2] [varchar](50) NULL,
    [PID_F10_C3] [varchar](50) NULL,
    [PID_F10_C4] [varchar](50) NULL,
    [PID_F10_C5] [varchar](50) NULL,
    [PID_F10_C6] [varchar](50) NULL,
    [PID_F11_C0] [varchar](max) NULL,
    [PID_F11_C1] [varchar](50) NULL,
    [PID_F11_C2] [varchar](50) NULL,
    [PID_F11_C3] [varchar](50) NULL,
    [PID_F11_C4] [varchar](50) NULL,
    [PID_F11_C5] [varchar](50) NULL,
    [PID_F11_C6] [varchar](30) NULL,
    [PID_F11_C7] [varchar](30) NULL,
    [PID_F11_C8] [varchar](30) NULL,
    [PID_F11_C9] [varchar](30) NULL,
    [PID_F12_C0] [varchar](max) NULL,
    [PID_F12_C1] [varchar](20) NULL,
    [PID_F13_C0] [varchar](max) NULL,
    [PID_F13_C1] [varchar](30) NULL,
    [PID_F13_C2] [varchar](30) NULL,
    [PID_F13_C3] [varchar](30) NULL,
    [PID_F13_C4] [varchar](30) NULL,
    [PID_F13_C5] [varchar](30) NULL,
    [PID_F13_C6] [varchar](30) NULL,
    [PID_F13_C7] [varchar](30) NULL,
    [PID_F13_C8] [varchar](30) NULL,
    [PID_F14_C0] [varchar](max) NULL,
    [PID_F14_C1] [varchar](30) NULL,
    [PID_F14_C2] [varchar](30) NULL,
    [PID_F14_C3] [varchar](30) NULL,
    [PID_F14_C4] [varchar](30) NULL,
    [PID_F14_C5] [varchar](30) NULL,
    [PID_F14_C6] [varchar](30) NULL,
    [PID_F14_C7] [varchar](30) NULL,
    [PID_F14_C8] [varchar](30) NULL,
    [PID_F15_C0] [varchar](max) NULL,
    [PID_F15_C1] [varchar](50) NULL,
    [PID_F15_C2] [varchar](50) NULL,
    [PID_F15_C3] [varchar](50) NULL,
    [PID_F15_C4] [varchar](50) NULL,
    [PID_F15_C5] [varchar](50) NULL,
    [PID_F15_C6] [varchar](50) NULL,
    [PID_F16_C0] [varchar](max) NULL,
    [PID_F16_C1] [varchar](50) NULL,
    [PID_F16_C2] [varchar](50) NULL,
    [PID_F16_C3] [varchar](50) NULL,
    [PID_F16_C4] [varchar](50) NULL,
    [PID_F16_C5] [varchar](50) NULL,
    [PID_F16_C6] [varchar](50) NULL,
    [PID_F17_C0] [varchar](max) NULL,
    [PID_F17_C1] [varchar](50) NULL,
    [PID_F17_C2] [varchar](50) NULL,
    [PID_F17_C3] [varchar](50) NULL,
    [PID_F17_C4] [varchar](50) NULL,
    [PID_F17_C5] [varchar](50) NULL,
    [PID_F17_C6] [varchar](50) NULL,
    [PID_F18_C0] [varchar](max) NULL,
    [PID_F18_C1] [varchar](20) NULL,
    [PID_F18_C2] [varchar](20) NULL,
    [PID_F18_C3] [varchar](20) NULL,
    [PID_F18_C4] [varchar](20) NULL,
    [PID_F18_C5] [varchar](20) NULL,
    [PID_F18_C6] [varchar](20) NULL,
    [PID_F19_C0] [varchar](max) NULL,
    [PID_F19_C1] [varchar](20) NULL,
    [PID_F20_C0] [varchar](max) NULL,
    [PID_F20_C1] [varchar](25) NULL,
    [PID_F20_C2] [varchar](25) NULL,
    [PID_F20_C3] [varchar](25) NULL,
    [PID_F21_C0] [varchar](max) NULL,
    [PID_F21_C1] [varchar](20) NULL,
    [PID_F21_C2] [varchar](20) NULL,
    [PID_F21_C3] [varchar](20) NULL,
    [PID_F21_C4] [varchar](20) NULL,
    [PID_F21_C5] [varchar](20) NULL,
    [PID_F21_C6] [varchar](20) NULL,
    [PID_F22_C0] [varchar](max) NULL,
    [PID_F22_C1] [varchar](50) NULL,
    [PID_F22_C2] [varchar](50) NULL,
    [PID_F22_C3] [varchar](50) NULL,
    [PID_F22_C4] [varchar](50) NULL,
    [PID_F22_C5] [varchar](50) NULL,
    [PID_F22_C6] [varchar](50) NULL,
    [PID_F23_C0] [varchar](max) NULL,
    [PID_F23_C1] [varchar](60) NULL,
    [PID_F24_C0] [varchar](max) NULL,
    [PID_F24_C1] [varchar](20) NULL,
    [PID_F25_C0] [varchar](max) NULL,
    [PID_F25_C1] [varchar](20) NULL,
    [PID_F26_C0] [varchar](max) NULL,
    [PID_F26_C1] [varchar](50) NULL,
    [PID_F26_C2] [varchar](50) NULL,
    [PID_F26_C3] [varchar](50) NULL,
    [PID_F26_C4] [varchar](50) NULL,
    [PID_F26_C5] [varchar](50) NULL,
    [PID_F26_C6] [varchar](50) NULL,
    [PID_F27_C0] [varchar](max) NULL,
    [PID_F27_C1] [varchar](50) NULL,
    [PID_F27_C2] [varchar](50) NULL,
    [PID_F27_C3] [varchar](50) NULL,
    [PID_F27_C4] [varchar](50) NULL,
    [PID_F27_C5] [varchar](50) NULL,
    [PID_F27_C6] [varchar](50) NULL,
    [PID_F28_C0] [varchar](max) NULL,
    [PID_F28_C1] [varchar](50) NULL,
    [PID_F28_C2] [varchar](50) NULL,
    [PID_F28_C3] [varchar](50) NULL,
    [PID_F28_C4] [varchar](50) NULL,
    [PID_F28_C5] [varchar](50) NULL,
    [PID_F28_C6] [varchar](50) NULL,
    [PID_F29_C0] [varchar](max) NULL,
    [PID_F29_C1] [varchar](26) NULL,
    [PID_F29_C2] [varchar](26) NULL,
    [PID_F30_C0] [varchar](max) NULL,
    [PID_F30_C1] [varchar](20) NULL
    ) ON [PRIMARY] TEXTIMAGE_ON [PRIMARY]
    GO


CREATE TABLE [dbo].[ZZZ_Segment_ORC_A](
    [MessageID] [varchar](50) NOT NULL,
    [IDX] [int] NOT NULL,
    [ORC_F1_C0] [varchar](max) NULL,
    [ORC_F1_C1] [varchar](20) NULL,
    [ORC_F2_C0] [varchar](max) NULL,
    [ORC_F2_C1] [varchar](22) NULL,
    [ORC_F2_C2] [varchar](22) NULL,
    [ORC_F2_C3] [varchar](22) NULL,
    [ORC_F2_C4] [varchar](22) NULL,
    [ORC_F3_C0] [varchar](max) NULL,
    [ORC_F3_C1] [varchar](22) NULL,
    [ORC_F3_C2] [varchar](22) NULL,
    [ORC_F3_C3] [varchar](22) NULL,
    [ORC_F3_C4] [varchar](22) NULL,
    [ORC_F4_C0] [varchar](max) NULL,
    [ORC_F4_C1] [varchar](22) NULL,
    [ORC_F4_C2] [varchar](22) NULL,
    [ORC_F4_C3] [varchar](22) NULL,
    [ORC_F4_C4] [varchar](22) NULL,
    [ORC_F5_C0] [varchar](max) NULL,
    [ORC_F5_C1] [varchar](20) NULL,
    [ORC_F6_C0] [varchar](max) NULL,
    [ORC_F6_C1] [varchar](20) NULL,
    [ORC_F7_C0] [varchar](max) NULL,
    [ORC_F7_C1] [varchar](40) NULL,
    [ORC_F7_C2] [varchar](40) NULL,
    [ORC_F7_C3] [varchar](40) NULL,
    [ORC_F7_C4] [varchar](30) NULL,
    [ORC_F7_C5] [varchar](30) NULL,
    [ORC_F7_C6] [varchar](30) NULL,
    [ORC_F7_C7] [varchar](30) NULL,
    [ORC_F7_C8] [varchar](max) NULL,
    [ORC_F7_C9] [varchar](30) NULL,
    [ORC_F8_C0] [varchar](max) NULL,
    [ORC_F8_C1] [varchar](50) NULL,
    [ORC_F8_C2] [varchar](50) NULL,
    [ORC_F8_C3] [varchar](50) NULL,
    [ORC_F8_C4] [varchar](50) NULL,
    [ORC_F9_C0] [varchar](max) NULL,
    [ORC_F9_C1] [varchar](26) NULL,
    [ORC_F9_C2] [varchar](26) NULL,
    [ORC_F10_C0] [varchar](max) NULL,
    [ORC_F10_C1] [varchar](50) NULL,
    [ORC_F10_C2] [varchar](50) NULL,
    [ORC_F10_C3] [varchar](50) NULL,
    [ORC_F10_C4] [varchar](50) NULL,
    [ORC_F10_C5] [varchar](50) NULL,
    [ORC_F10_C6] [varchar](50) NULL,
    [ORC_F10_C7] [varchar](50) NULL,
    [ORC_F11_C0] [varchar](max) NULL,
    [ORC_F11_C1] [varchar](50) NULL,
    [ORC_F11_C2] [varchar](50) NULL,
    [ORC_F11_C3] [varchar](50) NULL,
    [ORC_F11_C4] [varchar](50) NULL,
    [ORC_F11_C5] [varchar](50) NULL,
    [ORC_F11_C6] [varchar](50) NULL,
    [ORC_F11_C7] [varchar](50) NULL,
    [ORC_F12_C0] [varchar](max) NULL,
    [ORC_F12_C1] [varchar](50) NULL,
    [ORC_F12_C2] [varchar](50) NULL,
    [ORC_F12_C3] [varchar](50) NULL,
    [ORC_F12_C4] [varchar](50) NULL,
    [ORC_F12_C5] [varchar](50) NULL,
    [ORC_F12_C6] [varchar](50) NULL,
    [ORC_F12_C7] [varchar](50) NULL,
    [ORC_F13_C0] [varchar](max) NULL,
    [ORC_F13_C1] [varchar](30) NULL,
    [ORC_F13_C2] [varchar](30) NULL,
    [ORC_F13_C3] [varchar](30) NULL,
    [ORC_F13_C4] [varchar](30) NULL,
    [ORC_F13_C5] [varchar](30) NULL,
    [ORC_F13_C6] [varchar](30) NULL,
    [ORC_F13_C7] [varchar](30) NULL,
    [ORC_F13_C8] [varchar](30) NULL,
    [ORC_F13_C9] [varchar](30) NULL,
    [ORC_F14_C0] [varchar](max) NULL,
    [ORC_F14_C1] [varchar](30) NULL,
    [ORC_F14_C2] [varchar](30) NULL,
    [ORC_F14_C3] [varchar](30) NULL,
    [ORC_F14_C4] [varchar](30) NULL,
    [ORC_F14_C5] [varchar](30) NULL,
    [ORC_F14_C6] [varchar](30) NULL,
    [ORC_F14_C7] [varchar](30) NULL,
    [ORC_F14_C8] [varchar](30) NULL,
    [ORC_F15_C0] [varchar](max) NULL,
    [ORC_F15_C1] [varchar](26) NULL,
    [ORC_F15_C2] [varchar](26) NULL,
    [ORC_F16_C0] [varchar](max) NULL,
    [ORC_F16_C1] [varchar](50) NULL,
    [ORC_F16_C2] [varchar](50) NULL,
    [ORC_F16_C3] [varchar](50) NULL,
    [ORC_F16_C4] [varchar](50) NULL,
    [ORC_F16_C5] [varchar](50) NULL,
    [ORC_F16_C6] [varchar](50) NULL,
    [ORC_F17_C0] [varchar](max) NULL,
    [ORC_F17_C1] [varchar](50) NULL,
    [ORC_F17_C2] [varchar](50) NULL,
    [ORC_F17_C3] [varchar](50) NULL,
    [ORC_F17_C4] [varchar](50) NULL,
    [ORC_F17_C5] [varchar](50) NULL,
    [ORC_F17_C6] [varchar](50) NULL,
    [ORC_F18_C0] [varchar](max) NULL,
    [ORC_F18_C1] [varchar](50) NULL,
    [ORC_F18_C2] [varchar](50) NULL,
    [ORC_F18_C3] [varchar](50) NULL,
    [ORC_F18_C4] [varchar](50) NULL,
    [ORC_F18_C5] [varchar](50) NULL,
    [ORC_F18_C6] [varchar](50) NULL,
    [ORC_F19_C0] [varchar](max) NULL,
    [ORC_F19_C1] [varchar](50) NULL,
    [ORC_F19_C2] [varchar](50) NULL,
    [ORC_F19_C3] [varchar](50) NULL,
    [ORC_F19_C4] [varchar](50) NULL,
    [ORC_F19_C5] [varchar](50) NULL,
    [ORC_F19_C6] [varchar](50) NULL,
    [ORC_F19_C7] [varchar](50) NULL,
    [ORC_F20_C0] [varchar](max) NULL,
    [ORC_F20_C1] [varchar](50) NULL,
    [ORC_F20_C2] [varchar](50) NULL,
    [ORC_F20_C3] [varchar](50) NULL,
    [ORC_F20_C4] [varchar](50) NULL,
    [ORC_F20_C5] [varchar](50) NULL,
    [ORC_F20_C6] [varchar](50) NULL,
    [ORC_F21_C0] [varchar](max) NULL,
    [ORC_F21_C1] [varchar](50) NULL,
    [ORC_F21_C2] [varchar](30) NULL,
    [ORC_F21_C3] [varchar](30) NULL,
    [ORC_F21_C4] [varchar](30) NULL,
    [ORC_F21_C5] [varchar](30) NULL,
    [ORC_F21_C6] [varchar](30) NULL,
    [ORC_F21_C7] [varchar](30) NULL,
    [ORC_F21_C8] [varchar](30) NULL,
    [ORC_F22_C0] [varchar](max) NULL,
    [ORC_F22_C1] [varchar](50) NULL,
    [ORC_F22_C2] [varchar](50) NULL,
    [ORC_F22_C3] [varchar](50) NULL,
    [ORC_F22_C4] [varchar](50) NULL,
    [ORC_F22_C5] [varchar](50) NULL,
    [ORC_F22_C6] [varchar](30) NULL,
    [ORC_F22_C7] [varchar](30) NULL,
    [ORC_F22_C8] [varchar](30) NULL,
    [ORC_F22_C9] [varchar](30) NULL,
    [ORC_F23_C0] [varchar](max) NULL,
    [ORC_F23_C1] [varchar](30) NULL,
    [ORC_F23_C2] [varchar](30) NULL,
    [ORC_F23_C3] [varchar](30) NULL,
    [ORC_F23_C4] [varchar](30) NULL,
    [ORC_F23_C5] [varchar](30) NULL,
    [ORC_F23_C6] [varchar](30) NULL,
    [ORC_F23_C7] [varchar](30) NULL,
    [ORC_F23_C8] [varchar](30) NULL,
    [ORC_F24_C0] [varchar](max) NULL,
    [ORC_F24_C1] [varchar](50) NULL,
    [ORC_F24_C2] [varchar](50) NULL,
    [ORC_F24_C3] [varchar](50) NULL,
    [ORC_F24_C4] [varchar](50) NULL,
    [ORC_F24_C5] [varchar](50) NULL,
    [ORC_F24_C6] [varchar](30) NULL,
    [ORC_F24_C7] [varchar](30) NULL,
    [ORC_F24_C8] [varchar](30) NULL,
    [ORC_F24_C9] [varchar](30) NULL
    ) ON [PRIMARY] TEXTIMAGE_ON [PRIMARY]
    GO





    EXEC core.fn_dropifexists 'p_HarvestToPrimeExportProcess','LIS','PROCEDURE';
GO


/*
**
** 	Created by 		Date
**
**      Blasa  	 11-7-2018  Process to port data from Harvest LIS Program into Prime.  Executes on Labkey_public database
**
**               12-3-2018  Added validation to prevent more than one service request name per messageid from being processed.
**
**               5-29-2019  Modified program to include code to remove records that exits the program as result of record errors.
**
**               9-27-2019  Modified to include lab test panel units.
**
**               3-20-2020  Added other dataset types  from Harvest.   QCState initial status will be set as "Request: Sample Delivered".  Status = 26
**                     Note:All test types not "Biochemistry or Hematolgy" records will be process as a request, and therefore will not have
**                        task id to a Clinpath Runs record.
**                                             Miscellaneous in-house, Miscellaneous send out  
**
**               3-26-2020  Modified program to allow a process of updating the Clinpath runs data set when a Sample Id value exists that matches a
**                                         Clinpath Runs objectid value.
**
**               11-3-2020  Modified program to process @OrderNo that will have the value of a record's objectid from a lookup table.  The lookup table
**                                    will have both the objectid and sampleid from both Harvest and clinpath records.
**                              
**				 2-24-2021  Updated the Manual test section of this program to include @MessageIDPrime into ClinPath table, and the include the
**                                           objectid(RUnID) into the Harvest import log.
**
**              4-1-2021   Added "cln.createdby = 1896" to manual test section of Clinpath Runds update statement.
**
**             6-22-2021  Modified Manualtest originating request on Prime side to allow notification when testing were completed.
**
**             10-13-2021 Pass Sample Id as a link to Clinpath data set request id instead of the record objectid.
**		       11-9-2021   Added Vet information from HL7-Segmetn_PV1_A  column PV!_F7_C1
**             11-11-2021  Using lis.testpanellookup  primeabbrev column to compare test panel name code from a column called "obx_f3_c1"
**                                                having a table name of "ZZZ_Segment_OBX_A
**
**             3-11-2022  FOB 2 & 3 were being generated by Harvest automatically when original Lab Request from Prime contains
**                                           FOB 1 entries.  Note Harvest will add FOB 2 & 3 using the same sample id as the FOB 1 entry.
**
**			    3-28-2022  -  All Lab request from Prime will now be updated with Harvest's verified dates.
**
**              3-5-2024    Modified stored procedure to reflect changes made to Ultraport hL7 sql database.
**       
**              10-22-2025  Modified Clinpath Runs to include modified dates.
**
**              12-2-2026  Transferred storedprocedure from Labkey_public database onto Labkey.
**                              
**                              
**
**                Note:   @ProcSuccess = 1   Record entries into Prime succeeded without errors
**                        @ProcSuccess = 0   Record entries into Prime did not succeed because of some issue
**
**                        @RecordStatus = 'F'    New entries that needs to copied into Prime
**                        @RecordStatus = 'D'    Current Record on Prime that needs to be deleted on Prime side
**                        @RecordStatus = 'C'    Harvest Records that needs to be updated on Prime side.
**                                              (This will not be implemeneted on this version of the program)
**                        @RecordStatus = 'K'    Converted code section from @RecordStatus = 'D" to  @RecordStatus = 'K' so at not to process this types of records.
**
**                        @OrderNo = ''       Means the lab test order originated on Harvest.  If order originated on Prime,
**                                             the value should contain ClinpathRuns objectid.
**
**                         @MessageIDPrime value is stored into the description column of Study.ChemistryResults, EHR.tasks, Study.ClinpathRuns and 
**                                        Study.HematologyResults when new records are created. 
**
**
**			               @QCState_Status = 26       ---- Request: Sample Delivered
**			               @QCState_Status = 23       ---- Request: Pending
**
**
*/


      CREATE Procedure LIS.p_HarvestToPrimeExportProcess

	
AS 


DECLARE
              @SearchKey              Int,
			  @TempsearchKey	       Int,
			  @TaskId		           varchar(4000),
		      @ObjectId                Varchar(4000),
			  @SessionID               Int,
              @MessageIDPrime          varchar(200),
              @Date                    Smalldatetime,
              @RunID                   varchar(4000),
              @Servicename             varchar(400),
              @CollectionMethod        varchar(100),
              @Method                  varchar(100),
  			  @Tissue                  varchar(50),
              @TempResultsSearchKey    int,
              @ResultsSearchkey        int,
              @TestString              varchar(20),
              @TestPanelUnits          varchar(50),
              @ConvertNumeric          float,
              @TestPanelName           varchar(400),
              @formSort                smallint,
              @AnimalID                varchar(20),
              @Type                    varchar(100),
              @error                   integer,
              @errormsg                VARCHAR(MAX),
              @RecordStatus            varchar(5),
              @qualResult              varchar(200),
              @Remark                  varchar(100),
              @labvalueRange           varchar(100),
              @ProjectID               smallint,
              @ProcSuccess             smallint,
              @DeleteTaskID            varchar(4000),
              @OrderNo                 varchar(4000),
              @QCState_Status          smallint,
              @RequestID               varchar(4000),
              @VetID                   smallint



BEGIN


	----- Reset Temp Table

          Set @SessionID = 99000

    ---- Reset temp table			
         Delete LIS.TempHarvestToPrime  Where SessionID = @SessionID
				
	
	         If @@Error <> 0 
	                       GoTo Err_Proc

     ----- Reset Temp table prevent duplicate key error

                 Delete LIS.TasksTemp
                          Where Sessionid = @SessionID
   
              
                    If @@Error <> 0
	                   GoTo Err_Proc 


                 Delete LIS.TempChemResults
   			          Where Sessionid = @SessionID
   
              
                    If @@Error <> 0
	                  GoTo Err_Proc 


                Delete LIS.ClinPathRunsTemp 
                       Where Sessionid = @SessionID

              
                     If @@Error <> 0
	                   GoTo Err_Proc  

		      ---- Reset temp tables

                 Delete LIS.ChemResultsTemp
                  	 Where Sessionid = @SessionID

                 		 If @@Error <> 0
	                   			GoTo Err_Proc  

                 Delete LIS.HematologyResultsTemp
                     	 Where Sessionid = @SessionID

                	         If @@Error <> 0
	                                GoTo Err_Proc 


                 Delete LIS.RequestTemp 
                     	Where Sessionid = @SessionID

                	         If @@Error <> 0
	                                GoTo Err_Proc  


		
  ---- Create list of records to process if it exists

If not exists (select * from  dbo.ZZZ_HL7Data
	where processed = 0 )
BEGIN

GOTO No_Records

END

Insert into LIS.TempHarvestToPrime
select  @SessionID,
        MessageID,
        getdate()

from  dbo.ZZZ_HL7Data
where processed = 0


    If @@Error <> 0
	 GoTo Err_Proc

Set @TempsearchKey = 0
Set @SearchKey = 0

Select Top 1 @Searchkey = rowid  from LIS.TempHarvestToPrime Where SessionID = @SessionID

Order by rowid


 While @TempSearchKey < @SearchKey
 BEGIN

              ---- Intialized Message string

                Set @MessageIDPrime = ''
                Set @RunID   = ''
                Set @TaskID = ''
                Set @Date = null
                Set @Tissue = ''
                Set @Method = ''
                Set @RunID = ''
                Set @CollectionMethod = ''
                Set @AnimalID = ''
                Set @Date = null
                Set @Type = ''
                Set @Servicename =''
                Set @errormsg = ''
                Set @error  = 0
                Set @formSort = 0
                Set @RecordStatus = ''
                Set @Remark = ''
                Set @ProjectID = 625     ------ Default Project 0492   If undefined
                Set @ProcSuccess = 0
                Set @DeleteTaskID = ''
                Set @OrderNo = ''
                Set @QCState_Status  = 0
                Set @RequestID = Null
                Set @VetID = null
   

                     ------ Process HL7 Primary Data file

            Select @MessageIDPrime = MessageID from LIS.TempHarvestToPrime
                                   Where SessionID = @SessionID  And rowid = @Searchkey


                 ---- Evaluate if there are more than one monkey id per messageid

    If  (select  count(*) from dbo.ZZZ_Segment_pid_a
								where messageid =  @MessageIDPrime ) > 1
     BEGIN
                       --- Process at a later date

            BEGIN TRY
                    Update dbo.ZZZ_HL7Data
                    Set Processed = 3,
                        StatusMessage = 'ERROR: Duplicate Monkey ID per messageid'
                    Where MessageID = @MessageIDPrime

            END TRY
            BEGIN CATCH
            Set @Error = -126
                        Set @errormsg =  'Error update message: *' + @messageidPrime + '* into ZZZ_HL7Data' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
                                     GOTO Err_Proc
            END CATCH

           Set  @errormsg = 'More than one Monkey ID  per messageid'

                    GOTO Next_Record

    END   -----(Select count(*))

                     ---- Evaluate if there are more than one service request name per messageid

    If  (select  count(*) from dbo.ZZZ_Segment_obr_a
                      where messageid =  @MessageIDPrime ) > 1
    BEGIN
                           --- Process at a later date

            BEGIN TRY
            Update dbo.ZZZ_HL7Data
            Set Processed = 4,
                StatusMessage = 'ERROR: Duplicate Service Name per message id'
            Where MessageID = @MessageIDPrime

            END TRY
            BEGIN CATCH
            Set @Error = -127
                        Set @errormsg =  'Error update message: *' + @messageidPrime + '* into ZZZ_HL7Data' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
                                     GOTO Err_Proc
            END CATCH

            Set  @errormsg = 'More than one Service Request name per messageid'

                        GOTO Next_Record

    END   -----(Select count(*))


                     ------- Extract Status Flag
    If not exists(Select  ltrim(rtrim(obr.OBR_F25_C1))
					 FROM dbo.ZZZ_Segment_obr_a AS obr
                         Where obr.MessageId = @MessageIDPrime )
    BEGiN
                Set  @errormsg = 'Record Status is undefined'

                        GOTO Next_Record

    END


    Select   @RecordStatus = ltrim(rtrim(obr.OBR_F25_C1))
    FROM dbo.ZZZ_Segment_obr_a AS obr
    Where obr.MessageId = @MessageIDPrime


      ------------Extract Project Information

    If exists (Select  left(ltrim(rtrim(orc.ORC_F13_C4)),charindex(' ',ltrim(rtrim(orc.ORC_F13_C4)) ) -1) from dbo.ZZZ_Segment_ORC_a  orc
                             Where MessageID = @MessageIDPrime
                             And not (left(ltrim(rtrim(orc.ORC_F13_C4)),charindex(' ',ltrim(rtrim(orc.ORC_F13_C4)) ) -1) = 'Clin' )   )
    BEGIN

                              ------- Set project ID

                 Select  @ProjectID =  proj.project
                        from dbo.ZZZ_Segment_ORC_a  orc, EHR.Project proj
                        Where orc.MessageID = @MessageIDPrime
                          And left(ltrim(rtrim(orc.ORC_F13_C4)),charindex(' ',ltrim(rtrim(orc.ORC_F13_C4)) ) -1) = ltrim(rtrim(proj.name))


    END
        
                    ------- validate Animal iD is currently defined on Prime


   Select @AnimalID =  LTRIM(RTRIM(pid.PID_F2_C1)) FROM dbo.ZZZ_Segment_PID_A AS pid WHERE pid.MessageID = @MessageIDPrime

    If not exists(Select * from studydataset.c6d203_demographics Where participantid = @AnimalID  And qcstate = 18)

    BEGiN

                   Set  @errormsg = 'Animal ID is undefined on Prime'

                            GOTO Next_Record

    END

                           ------ Test Monkey IDs - do not process

     IF @AnimalID in ('11111T','36666T')
    BEGIN
                Set  @errormsg = 'Test Monkey IDS - do not process'

                        GOTO Next_Record

    END

                        ----Use Verified Date as record date

   IF not exists( Select obr.OBR_F22_C1  FROM dbo.ZZZ_Segment_obr_a AS obr
                                     Where obr.MessageId = @MessageIDPrime  )
    BEGIN

                Set  @errormsg = 'Record Verified Date is undefined'

                        GOTO Next_Record

    END
				     ---Parse original date and convert into readable date format

    Select @Date = left(obr.OBR_F22_C1, 4) + '-' + right(left(obr.OBR_F22_C1, 6),2) + '-' + right(left(obr.OBR_F22_C1, 8),2)
        + ' ' + right(left(obr.OBR_F22_C1, 10),2)  + ':' + right(left(obr.OBR_F22_C1, 12),2)
                    FROM dbo.ZZZ_Segment_obr_a AS obr
                    Where obr.MessageId = @MessageIDPrime



----- Capture the remark information if it exists and record it into the Clinpath table

    Select 	@Remark = nte.NTE_F3_C1
            FROM dbo.ZZZ_Segment_NTE_A AS nte
            Where MessageID = @MessageIDPrime

      ------ Data type coming from select statement will not allow direct removal of leading and trailing spaces
    Set @Remark =ltrim(rtrim(@Remark))

                  ----- Ensure that the Service Request name is defined within lookup table
                                           
  If not exists(Select * from ehr_lookups.labwork_services  a, dbo.ZZZ_Segment_obr_a obr
                                        Where rtrim(ltrim(a.servicename)) = rtrim(ltrim(obr.OBR_F4_C2))
	                                 And obr.MessageID = @MessageIDPrime   )

    BEGIN

                Set  @errormsg = 'Service Request Name is undefined'

                        GOTO Next_Record

    END

    select  @ServiceName = rtrim(ltrim(a.servicename)), @Type = a.dataset, @Tissue = coalesce(ltrim(rtrim(a.tissue)), ''), @Method =                   coalesce(ltrim(rtrim(a.method)), ''),
            @CollectionMethod = coalesce(ltrim(rtrim(a.collectionmethod)), '')

            from ehr_lookups.labwork_services  a, dbo.ZZZ_Segment_obr_a obr
            Where rtrim(ltrim(a.servicename)) = rtrim(ltrim(obr.OBR_F4_C2))
              And obr.MessageID = @MessageIDPrime



  ---- Translate blank into Null
    If @Tissue = ''
        Set @Tissue = Null

    If @Method = ''
        Set @Method = Null

    If @Collectionmethod = ''
        Set @Collectionmethod = Null


    ---- Set QcState based on data set type
    If @Type = 'Biochemistry' or  @Type = 'Hematology'
        Set @QCState_Status = 18       -----Completed

    else
        Set @QCState_Status = 26       ---- Sample Delivered status


    ------- Extract Clinpath Animal ID from Harvest when lab request originated on Prime as a request.  Harvest's Sample ID column.

    If exists (select * from dbo.ZZZ_Segment_obr_a obr, [LIS].[HarvestSampleID] cln where obr.messageid = @MessageIDPrime
                And cast(obr.OBR_F3_C1 as integer) = cln.sampleid  )     ---- compare Harvest Sample ID and  HarvestsampleID sampleID

    BEGIN

    Select @OrderNo = cln.requestID from dbo.ZZZ_Segment_obr_a obr, [LIS].[HarvestSampleID]  cln
        where obr.messageid = @MessageIDPrime
             And cast(obr.OBR_F3_C1 as integer) = cln.sampleid       ---- compare Harvest Control ID and ClinpathRuns ObjectID


    END  ---(If exists)

                ----- Extract Vet id from HL 7 Segment

    If exists (Select * from dbo.ZZZ_Segment_pv1_a   Where messageid = @MessageIDPrime)
    BEGIN
    Select @VetID =pv.pv1_f7_c1 from dbo.ZZZ_Segment_pv1_a  pv Where pv.messageid = @MessageIDPrime

    END   ---(If exists)

                 ------- Process all lab records except Misc Test data

    If (@RecordStatus = 'F' And  (@Type = 'Biochemistry' or  @Type = 'Hematology'))
    BEGIN

     BEGIN TRY

       Set @TaskID = NEWID()         ----- Task Record Object ID


              ---- Generate a Task id record

                 Insert into LIS.TasksTemp 
                   ( SessionID,
                    taskid,
                    description,
                    title,
                    qcstate,
                    formType,
                    category, 
                    container,
                    assignedto,
                    created,
                    createdby,
                    modified,
                    modifiedby

                   )

	     Values  (
           @SessionID,
		   @TaskID,
           @MessageIDPrime,
		   @AnimalID + ' ' + cast(@Date as varchar(50)) ,   	        ------ Title  consist of animal id and Clinpath date
		   @QCState_Status,                     	---- Qc State (Completed)
		   'Labwork',              			 ------ FormType
		   'task',                 			 -----  category,
		  'CD17027B-C55F-102F-9907-5107380A54BE',    ---- EHR Container
		   1896,                                     -------- Assigned To (Clinpath)
		   getdate(),                                ------- Create Date
		   1896, 				                     -------- Created By
		   getdate(), 				                 ------- Modified Date
		   1896					                        ----- Modified by  (Clinpath)

                    )

   END TRY
    BEGIN CATCH
    Set @Error = -128
                Set @errormsg =  'Error inserting message: *' + @messageidPrime + '* into EHR.TASKSTemp' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
                GOTO Err_Proc
    END CATCH


                         ------ Create a new Clinpath record only when no lab request was submitted through Prime
   If @OrderNo = ''
   BEGIN
                      ---Process all records from Clinical_Path_OBR records

                        Set @RunID = NEWID()       ----- RunID from ClinpathRuns dataset  Object ID  

    BEGIN TRY
       Insert into LIS.ClinPathRunsTemp
                         (SessionID,
                          description,     ------MessageID
                          type,
			              taskid,
                          qcstate,
                          Participantid,  ----- Animal ID
                          Date,         -----Verified Date
                          serviceRequested,   ----Service Request Name
                          chargetype ,    ------ Charge Type
                          ObjectID,      
                          TechName,
                          TechInitials,
                          ProcessDate,
                          project,
                          collectionMethod  ,
                          method,
                          tissue,
                          createdby,
                          modifiedby,
                          formSort,
                          remark,
                          performedby, 
                          vet           
                          )

            Select @SessionID,
                   @MessageIDPrime,
                   @Type,        			------- Type of dataset
                   @TaskID,
                   @QCState_Status,              		-------- QCState  completed
                   @AnimalID,           			 ------ AnimalID
                   @Date,                 			---- Verified Date
                   @ServiceName,         			----- Service Request Name
                   'Clinpath',             			 ------ Charge Type
                   @RunID,                			 -------Objectid  will be used as run id
                   obr.OBR_F10_C2 +', ' + obr.OBR_F10_C3,	     ----- Technician Last name and firstname
                   obr.OBR_F34_C2,           			---- Tech Initials
                   getdate() ,               			----- Processed Date
                   @ProjectID,                 			 -----Project iD
                   @CollectionMethod,
                   @Method,
                   @Tissue,
                   1896,                      			----- Createdby
                   1896 ,                     			----- Modifiedby
                   1 ,                         		----- form sort
                   @Remark,                      		------Comments
                   'Clinpath',                                  ----- performed by
                   @VetID

        FROM dbo.ZZZ_Segment_obr_a AS obr
           WHERE obr.MessageId = @MessageIDPrime
          AND LTRIM(RTRIM(obr.OBR_F25_C1)) = 'F'

    END TRY
    BEGIN CATCH
    Set @Error = -129
                Set @errormsg =  'Error inserting message: *' + @messageidPrime + '* into ClinPathRuns' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
                    GOTO Err_Proc
    END CATCH


END
ELSE
BEGIN
                          -------- Update ClnPathRuns record for @Orderno that has an requestid value

  If exists(Select * from  studydataset.c6d199_clinpathruns  cln Where cln.requestID = @OrderNo
						        And  cln.participantid = @AnimalID   And ltrim(rtrim(cln.servicerequested)) = @Servicename)
   BEGIN

                 Select @RunID = cln.objectid  from  studydataset.c6d199_clinpathruns  cln Where cln.requestID = @OrderNo
                                            And  cln.participantid = @AnimalID
                                            And ltrim(rtrim(cln.servicerequested)) = @Servicename

      BEGiN TRY

                UPDATE Cln
                Set cln.taskid = @TaskID,
                    cln.qcstate =  @QCState_Status,               -----Change QCState
                    cln.chargetype = 'Clinpath',
                    cln.tissue = @Tissue,
                    cln.remark = @Remark,
                    cln.collectionMethod = @CollectionMethod,
                    cln.method = @Method,
                    cln.modifiedby = 1896,
                    cln.description = @MessageiDprime,
                    cln.performedby = 'Clinpath',
                    cln.date = @Date ,                     ----- verified date
                    cln.modified = getdate()              -----modified date


                 from  studydataset.c6d199_clinpathruns   cln where cln.requestid = @OrderNo
                      And  cln.participantid = @AnimalID
                      And ltrim(rtrim(cln.servicerequested)) = @Servicename

        END TRY
        BEGIN CATCH
        Set @Error = -130
        Set @errormsg =  'Error Updating message: *' + @messageidPrime + 'Updating studydataset.c6d199_clinpathruns  for service request records' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
                                        GOTO Err_Proc
        END CATCH


END   ----(   If exists )
ELSE
 BEGIN
			  -----No existing Clinpath record found with current requestid

                    GOTO Next_Record

  END    ----(   If not exists )

END    -----(If @OrderNo = '')


  			                     
              ----- Reset Chemresults temp table

          Delete  LIS.TempChemResults Where SessionID = @SessionID
                                               And MessageID = @MessageIDPrime

                ------ Generate the Chemresults data
        BEGIN TRY
        Insert into LIS.TempChemResults
        Select @sessionID,
               @MessageIDPrime,
               ltrim(rtrim(obx.OBX_F3_C1)) ,     ----Panel TestName code
               obx.OBX_RESULTDATA,               ----- Lab Test Panel Value
               ltrim(rtrim(obx.OBX_F6_C1)) ,       ------ Lab Test Panel Units
               ltrim(rtrim(obx.OBX_F7_C1 ))          ----Lab Value Range


        from  dbo.ZZZ_Segment_obx_a AS obx
        WHERE obx.MessageId = @MessageIDPrime
          AND obx.OBX_F11_C1 = 'F'
        Order by cast(OBX_F1_C1 as smallint)


        END TRY
        BEGIN CATCH
        Set @Error = -131
                    Set @errormsg =  'Error inserting message: *' + @messageidPrime + '* into TempChemResults' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
                    GOTO Err_Proc
        END CATCH

                          ---- Initialize Test Results variables

        Set  @TempResultsSearchKey = 0
        Set @ResultsSearchkey = 0
        Set @formsort = 0


        Select top 1  @ResultsSearchkey = rowid from LIS.TempChemResults Where SessionID = @SessionID
                                                                           And MessageID = @MessageIDPrime
        Order by Rowid

        While @TempResultsSearchKey < @ResultsSearchKey
        Begin
                             ---- Initialize variables

                            Set @TestString = ''
                            Set @TestPanelUnits = ''
                            Set @ConvertNumeric = 0.0
                            Set @TestPanelName = ''
                            Set @TestPanelUnits = ''
                            Set @qualResult = ''
                            Set @labvalueRange = ''
                            Set @errorMsg = ''
                            Set @error = 0


         If not exists(Select  *  from LIS.TempChemResults a, LIS.TestpanelLookup b  Where a.SessionID = @SessionID
                              And  rtrim(a.testname) = rtrim(b.primeabbrev)     ----compare test panel codes
                            And a.MessageID = @MessageIDPrime
                            And a.rowid = @ResultsSearchkey     )
        BEGIN

                    Set  @errormsg = 'Panel Test Name is undefined'

                            GOTO  Next_Results_Record

        END

           ------Extract the Abbreviation name of the test name from lookup table

        Select  @TestString = a.TestValue, @labvalueRange = a.labvalueRange,  @TestPanelName = b.TestPanelAbbrev
        from LIS.TempChemResults a, LIS.TestpanelLookup b  Where a.SessionID = @SessionID
                                                             And rtrim(a.testname) = rtrim(b.primeabbrev)     ----compare test panel codes
                                                             And a.MessageID = @MessageIDPrime
                                                             And a.rowid = @ResultsSearchkey



                                ----- Modify test units to match Prime settings
        If exists(select * from ehr_lookups.lab_tests a where ltrim(rtrim(a.testid)) = ltrim(rtrim(@TestPanelName)) And a.type in ('Hematology','Biochemistry') )
        BEGIN

        Select @TestPanelUnits = a.units from ehr_lookups.lab_tests a
                                         where upper(ltrim(rtrim(a.testid))) = upper(ltrim(rtrim(@TestPanelName)))
                                         And a.type in ('Hematology','Biochemistry')
        END


                          ----- Translate char test value into Float data type

       If isnumeric(@TestString) = 1 and (@TestString like '%+%' or @TestString like '%-%')
        BEGIN
                                      Set @ConvertNumeric = Null
                                      Set @qualResult = @TestString
        END
        Else IF isnumeric(@TestString) = 1 and not(@TestString like '%+%' or @TestString like '%-%')
        Begin
                                       ------ True numeric value without + or minus sign prefix
                                         Set @ConvertNumeric = @TestString

        END
        Else IF isnumeric(@TestString) = 0
        BEGIN
                                         ----route all comments into remark column
                                     Set @ConvertNumeric = Null
                                     Set @qualResult = @TestString
        END

                        Set @formSort = @formsort + 1

                --- Proceed and Process ChemResults using assigned messageid

        If (@Type = 'Biochemistry')
        BEGIN


        BEGIN TRY

        INSERT INTO LIS.ChemResultsTemp
			                 (SessionID,
                             description,   ------ Message ID
                             taskid,       -------Task ID
                             runid,
                             qcstate,       --------- QCState
                             participantid,   ------- Animal ID
                             date,         -----Verified Date
                             testid,       ---- Test Name
                             result ,    ------ Lab results
                             units,       ----- recorded and transfered into Prime
                             performedby, 
                             createdby,
                             modifiedby,
                             ProcessDate,
                             objectid,
                             formSort,
                             qualResult,                 
                             labvalueRange
                             
                          )
     
			Values( @SessionID,
			                   @MessageIDPrime,
                               @TaskID,
                               @RunID,
                                18,                           -----QCState
                               @AnimalID,
                               @Date,
			                   @TestPanelName,                   ----- Test Name
				               @ConvertNumeric,                ---- Lab values
                               @TestPanelUnits ,                --- Units
                                'Clinpath',                        ----- performed by
                                 1896,                              ----- Created by Clinpath
                                 1896,                            -----Modified by Clinpath
                                 getdate(),                        -----ProcessDate
                                 NEWID() ,                       ------ Object id
                                @formSort,
                                @qualResult ,                     -------Qualitative Results
                                @labvalueRange
                                   )

            END TRY
            BEGIN CATCH
            Set @Error = -132
                        Set @errormsg =  'Error inserting message: *' + @messageidPrime + '* into ChemResultsTemp' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
                                     GOTO Err_Proc
            END CATCH



         END ----(if @Type = 'Biochemistry')


        If (@Type = 'Hematology')
        BEGIN

                 --- Proceed and Process Hematology Results using assigned messageid

        BEGIN TRY

               INSERT INTO LIS.HematologyResultsTemp
			                (SessionID,
                             description,   ------ Message ID
                             taskid,       -------Task ID
                             runid,
                             qcstate,       --------- QCState
                             participantid,   ------- Animal ID
                             date,         -----Verified Date
                             testid,       ---- Test Name
                             result ,    ------ Lab results
                             units,    ----- recorded and transfered into Prime
                             performedby, 
                             createdby,
                             modifiedby,
                             ProcessDate,
                             objectid,
                             formSort,
                             qualResult,
                             LabValueRange
                             
                          )
     
			        Values( @SessionID,
			                  @MessageIDPrime,
                               @TaskID,
                               @RunID,
                                18,                             -----QCState
                               @AnimalID,
                               @Date,
			                   @TestPanelName,                   ----- Test Name
				               @ConvertNumeric,                   ---- Lab values
                               @TestPanelUnits ,                  --- Units
                                'Clinpath',                        ----- performed by
                                 1896,                              ----- Created by Clinpath
                                 1896,                            -----Modified by Clinpath
                                 getdate(),                        -----ProcessDate
                                 NEWID() ,                       ------ Object id
                                @formSort,
                                 @qualResult ,                             -----Qualitative Results
                                @LabValueRange
                                   )

        END TRY
        BEGIN CATCH
        Set @Error = -133
                    Set @errormsg =  'Error inserting message: *' + @messageidPrime + '* into HamatologyResultsTemp' +
                                      CHAR(13)+CHAR(10) + ERROR_MESSAGE()
                                 GOTO Err_Proc
        END CATCH



            END   -----(If @Type = 'Hematology')


             Next_Results_Record: 
       
                         ----- Proceed and fetch the next lab test results

                              Set @TempResultsSearchKey = @ResultsSearchKey

            Select Top 1 @ResultsSearchKey = rowid from LIS.TempChemResults
                               Where SessionID = @SessionID
                               And rowid > @TempResultsSearchKey
                               Order by Rowid


END ----   While @TempResultsSearchKey

       			--------Set Process succeeded flag
                       Set @ProcSuccess = 1

END  -----  If (@RecordStatus = 'F' And  (@Type = 'Biochemistry' or  @Type = 'Hematology'))



                  --------Process only Misc Test entries

If (@RecordStatus = 'F' And  (@Type <> 'Biochemistry' And  @Type <> 'Hematology'))
BEGIN
           
              ----- determine if test originated on Prime as a request

If (@OrderNo = '')
BEGIN

    BEGIN TRY

                 Set @RequestID = NEWID()         ----- Task Record Object ID
         

 
              ---- Generate a Request id record

                 Insert into LIS.RequestTemp 
                   ( SessionID,
                     requestid,
                    description,
                    title,
                    qcstate,
                    formType,
                    container,
                    created,
                    createdby,
                    modified,
                    modifiedby,
                    priority,
                    notify1,
                    sendemail

                   )

	     Values  (
                   @SessionID,
		           @RequestID,
                   @MessageIDPrime,
		          'Labwork Requests' ,   	        ------ Title  consist of animal id and Clinpath date
		           26,                     	                                ---- Qc State (Requested: Sample Delivered)
		          'Labwork Request',              			         ------ FormType
		          'CD17027B-C55F-102F-9907-5107380A54BE',                         ---- EHR Container
	              getdate(),                                                    ------- Create Date
		          1896, 				                          -------- Created By
		          getdate(), 				                          ------- Modified Date
		           1896,				                           ----- Modified by  (Clinpath)
                   'Routine',                                                      ----- Priority
                    1896,                                                          -----Notify1  Clinpath
                    0                                                              ------ send email notifcation ---No
                 
                    )

    END TRY
    BEGIN CATCH
    Set @Error = -149
                Set @errormsg =  'Error inserting message: *' + @messageidPrime + '* into LIS.RequestTemp' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
                GOTO Err_Proc
    END CATCH

                      ---Process all records from Clinical_Path_OBR records

             Set @RunID = NEWID()       ----- RunID from ClinpathRuns dataset  Object ID

    BEGIN TRY
               Insert into LIS.ClinPathRunsTemp
                         (SessionID,
                          description,     ------MessageID
                          type,
			              taskid,
                          qcstate,
                          Participantid,  ----- Animal ID
                          Date,         -----Verified Date
                          serviceRequested,   ----Service Request Name
                          chargetype ,    ------ Charge Type
                          ObjectID,      
                          TechName,
                          TechInitials,
                          ProcessDate,
                          project,
                          collectionMethod  ,
                          method,
                          tissue,
                          createdby,
                          modifiedby,
                          formSort,
                          remark,
                          performedby,
                          requestid,
                          vet
                                    
                          )

                Select @SessionID,
               @MessageIDPrime,
               @Type,        			------- Type of dataset
               Null,                                    ----- Task iD is Null since this is set as a request
               26,              		           -------- QCState set as "Request: Sample Delivered"
               @AnimalID,           			 ------ AnimalID
               @Date,                 			---- Verified Date
               @ServiceName,         			----- Service Request Name
               'Clinpath',             			 ------ Charge Type
               @RunID,                			 -------Objectid  will be used as run id
               obr.OBR_F10_C2 +', ' + obr.OBR_F10_C3,	     ----- Technician Last name and firstname
               obr.OBR_F34_C2,           			---- Tech Initials
               getdate() ,               			----- Processed Date
               @ProjectID,                 			 -----Project iD
               @CollectionMethod,
               @Method,
               @Tissue,
               1896,                      			----- Createdby
               1896 ,                     			----- Modifiedby
               1 ,                         		----- form sort
               @Remark,                      		------Comments
               'Clinpath',                                  ----- performed by
               @RequestId,                                   ----- Request ID
               @VetID                                         ------ Vet

                FROM dbo.ZZZ_Segment_obr_a AS obr
                    WHERE obr.MessageId = @MessageIDPrime
                     AND LTRIM(RTRIM(obr.OBR_F25_C1)) = 'F'

    END TRY
    BEGIN CATCH
    Set @Error = -150
                Set @errormsg =  'Error inserting message: *' + @messageidPrime + '* into ClinPathRuns' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
                    GOTO Err_Proc
    END CATCH

                 --------Set Process succeeded flag

                        Set @ProcSuccess = 1

END   ----- If (@OrderNo = '')


                       -----Process manual test orders that already have ClinpathRuns request record on Prime
If (@OrderNo <> '')
    BEGIN
                        ------- Update EHR.Request

             If exists (Select Rq.requestid from  EHR.Requests  Rq  Where Rq.requestid = @OrderNo )
    BEGIN

                Set  @RequestID = @OrderNo

        BEGIN TRY
                Update Rq
                     set Rq.qcstate = 26,     -------- QCState set as "Request: Sample Delivered"
                        Rq.modifiedby = 1896,          ----- clinpath
                        Rq.description =  @MessageIDPrime,  ----Message ID
                        Rq.sendemail = 1 ,
                        Rq.title = 'Labwork Requests' ,
                        Rq.priority = 'Routine',
                        Rq.modified = getdate()

                        From EHR.Requests  Rq
                    Where Rq.requestid = @RequestID

        END TRY
        BEGIN CATCH
        Set @Error = -173
                    Set @errormsg =  'Error inserting message: *' + @messageidPrime + '* update EHR.Request' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
                        GOTO Err_Proc
        END CATCH

END

                        --------@OrderNo contains the specific clinpathruns objectid that corresponds to a record that has the messageid

If exists (Select * from studydataset.c6d199_clinpathruns cln  Where cln.requestid = @OrderNo
						        And  cln.participantid = @AnimalID
                                         And ltrim(rtrim(cln.servicerequested)) = @Servicename)
BEGIN


        BEGIN TRY
                        Update cln
                        set  cln.qcstate = 26,    -------- QCState set as "Request: Sample Delivered"
                             cln.chargetype = 'Clinpath' ,
                             cln.date = @date ,           ----verified date
                             cln.performedby = 'Clinpath',      ---- clinpath
                             cln.modifiedby = 1896,          ----- clinpath
                             cln.description =  @MessageIDPrime,  ----Message ID
                             cln.modified = getdate()            ------Modified date


                              from  studydataset.c6d199_clinpathruns cln where cln.requestid = @OrderNo
                                                                And  cln.participantid = @AnimalID
                                                                And ltrim(rtrim(cln.servicerequested)) = @Servicename

        -------Set Process succeeded flag
        Set @ProcSuccess = 1
        END TRY
        BEGIN CATCH
        Set @Error = -160
                    Set @errormsg =  'Error inserting message: *' + @messageidPrime + '* update ClinPathRuns' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
                        GOTO Err_Proc
        END CATCH

END



                        --------Create new clinpath records for additional manual test entries created by Harvest that uses the same sample ids
                        -----  that were created by an original Manual lab request entries through Prime.

If not exists (Select * from studydataset.c6d199_clinpathruns cln  Where cln.requestid = @OrderNo
						        And  cln.participantid = @AnimalID
                                And ltrim(rtrim(cln.servicerequested)) = @Servicename)
BEGIN
   			---Process all records from Clinical_Path_OBR records

                         Set @RequestID = @OrderNo
                         Set @RunID  = NEWID()       ----- RunID from ClinpathRuns dataset  Object ID  

        BEGIN TRY
                        Insert into LIS.ClinPathRunsTemp
                                 (SessionID,
                                  description,     ------MessageID
                                  type,
                                  taskid,
                                  qcstate,
                                  Participantid,  ----- Animal ID
                                  Date,         -----Verified Date
                                  serviceRequested,   ----Service Request Name
                                  chargetype ,    ------ Charge Type
                                  ObjectID,
                                  TechName,
                                  TechInitials,
                                  ProcessDate,
                                  project,
                                  collectionMethod  ,
                                  method,
                                  tissue,
                                  createdby,
                                  modifiedby,
                                  formSort,
                                  remark,
                                  performedby,
                                  requestid,
                                  vet

                                  )

                        Select @SessionID,
                               @MessageIDPrime,
                               @Type,        			           ------- Type of dataset
                               Null,                                    ----- Task iD is Null since this is set as a request
                               26,              		           -------- QCState set as "Request: Sample Delivered"
                               @AnimalID,           			 ------ AnimalID
                               @Date,                 			---- Verified Date
                               @ServiceName,         			----- Service Request Name
                               'Clinpath',             			 ------ Charge Type
                               @RunID,                			 -------Objectid  will be used as run id
                               obr.OBR_F10_C2 +', ' + obr.OBR_F10_C3,	     ----- Technician Last name and firstname
                               obr.OBR_F34_C2,           			---- Tech Initials
                               getdate() ,               			----- Processed Date
                               @ProjectID,                 			 -----Project iD
                               @CollectionMethod,
                               @Method,
                               @Tissue,
                               1896,                      			----- Createdby
                               1896 ,                     			----- Modifiedby
                               1 ,                         		----- form sort
                               @Remark,                      		------Comments
                               'Clinpath',                                  ----- performed by
                               @RequestId,                                   ----- Request ID
                               @VetID                                         ------ Vet

                            FROM dbo.ZZZ_Segment_obr_a AS obr
                            WHERE obr.MessageId = @MessageIDPrime
                              AND LTRIM(RTRIM(obr.OBR_F25_C1)) = 'F'

        END TRY
        BEGIN CATCH
        Set @Error = -150
                    Set @errormsg =  'Error inserting message: *' + @messageidPrime + '* into ClinPathRuns' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
                        GOTO Err_Proc
        END CATCH



                 --------Set Process succeeded flag

                    Set @ProcSuccess = 1

END

END   ---- If (@OrderNo <> '')


END  ------ If (@RecordStatus = 'F' And  (@Type <> 'Biochemistry' And  @Type <> 'Hematology'))



                ------- Not processing @RecordStatus = 'D'.  Converting to @RecordStatus= 'K' don't Process at All.
If @RecordStatus = 'K'
BEGIN
			---Extract the taskID to be deleted

    if not exists (Select * from studydataset.c6d199_clinpathruns  Where  cast(description as varchar(100))  = @MessageIDPrime
				 And participantid = @AnimalID )
        BEGIN
                ---- Unable to extract valid task id, move on to the next record
                                    GOTO Next_Record
        END

       Select @DeleteTaskID = taskid  from studydataset.c6d199_clinpathruns  Where  cast(description as varchar(100))  = @MessageIDPrime
                                                                               And participantid = @AnimalID

    If Exists(Select * from studydataset.c6d206_chemistryresults Where  cast(description as varchar(100))  = @MessageIDPrime
				 And participantid = @AnimalID And taskid  = @DeleteTaskID)
    BEGIN
            BEGIN TRY
                                       Delete studydataset.c6d206_chemistryresults
                                               Where  cast(description as varchar(100))  = @MessageIDPrime
                               And participantid = @AnimalID
                               And taskid  = @DeleteTaskID
            END TRY
            BEGIN CATCH
            Set @Error = -121
                     Set @errormsg =  'Error Deleting message: *' + @messageidPrime + '* Deleting Prime Chemistry Results record' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
                                              GOTO Err_Proc
            END CATCH

    END   -----(If exists)

    If Exists(Select * from studydataset.c6d168_hematologyresults Where  cast(description as varchar(100))  = @MessageIDPrime
					 And participantid = @AnimalID And taskid  = @DeleteTaskID )
    BEGIN
            BEGIN TRY
                                       Delete studydataset.c6d168_hematologyresults
                                               Where  cast(description as varchar(100))  = @MessageIDPrime
                               And participantid = @AnimalID
                               And taskid  = @DeleteTaskID
            END TRY
            BEGIN CATCH
            Set @Error = -122
                    Set @errormsg =  'Error Deleting message: *' + @messageidPrime + '* Deleting Prime Chemistry Results record' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
                                              GOTO Err_Proc
            END CATCH

   END   -----(If exists)

   If Exists(Select * from studydataset.c6d199_clinpathrun Where  cast(description as varchar(100))  = @MessageIDPrime
					 And participantid = @AnimalID And taskid  = @DeleteTaskID )
   BEGIN


        BEGIN TRY
                                   Delete studydataset.c6d199_clinpathrun
                                           Where  cast(description as varchar(100))  = @MessageIDPrime
                           And participantid = @AnimalID
                                           And taskid  = @DeleteTaskID

        END TRY
        BEGIN CATCH
        Set @Error = -134
                            Set @errormsg =  'Error Deleting message: *' + @messageidPrime + '* Deleting Prime ClinpathRuns record' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
                                          GOTO Err_Proc
        END CATCH

    END   -----(If exists)

    If Exists(Select * from ehr.tasks Where cast(description as varchar(100)) = @MessageIDPrime
					 And taskid  = @DeleteTaskID )
    BEGIN
            BEGIN TRY
                       Delete ehr.tasks
                               Where cast(description as varchar(100))  = @MessageIDPrime
                                And taskid  = @DeleteTaskID

            END TRY
            BEGIN CATCH
            Set @Error = -135
                           Set @errormsg =  'Error Deleting message: *' + @messageidPrime + '* Deleting Prime EHR.tasks record' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
                                              GOTO Err_Proc
            END CATCH

    END   -----(If exists)


			----Succeeded in deleting Prime record
                        Set @TaskID = @DeleteTaskID
			            Set @ProcSuccess = 1

END ---(IF @RecordStatus = 'K')


                ------- Record Entries into Prime Succeeded
If @ProcSuccess = 1
BEGIN
              Set @errorMsg = 'Successful entry into Prime dataset'

             ----- Create a record log entry for this process
        BEGIN TRY
        INSERT INTO LIS.HL7_IMPORT_LOG (MESSAGE_ID, VERIFIED_DATE, RESULT_STATUS, IMPORT_STATUS, PATIENT_ID, IMPORT_TEXT,ENTRY_DATE_TM, RUNID, SERVICENAME, TYPE, TASKID)
                            VALUES (@messageIdPrime, @Date, @RecordStatus, @error, @animalid, @errorMsg, getdate(), @RunID, @servicename, @type, @TaskID)
        END TRY
        BEGIN CATCH
        Set @Error = -125
                    Set @errormsg =  'Error inserting message: *' + @messageidPrime + '* into ImportLogMessage' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
                                 GOTO Err_Proc
        END CATCH

             ------- Update Source Main data source as being processed

        BEGIN TRY
        Update dbo.ZZZ_HL7Data
        Set Processed = 1,
            StatusMessage = 'SUCCESS: Processed Successfully'
        Where MessageID = @MessageIDPrime

        END TRY
        BEGIN CATCH
        Set @Error = -136
                    Set @errormsg =  'Error update message: *' + @messageidPrime + '* into ZZZ_HL7Data' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
                                 GOTO Err_Proc
        END CATCH

END   -----(If @ProcSuccess = 1)



Next_Record:


                   ------- Record Entries into Prime was not successful
If @ProcSuccess = 0
BEGIN
        BEGIN TRY
        INSERT INTO LIS.HL7_IMPORT_LOG (MESSAGE_ID, VERIFIED_DATE, RESULT_STATUS, IMPORT_STATUS, PATIENT_ID, IMPORT_TEXT,ENTRY_DATE_TM, RUNID, SERVICENAME, TYPE, TASKID)
                            VALUES (@messageIdPrime, @Date, @RecordStatus, @error, @animalid, @errorMsg, getdate(), @RunID, @servicename, @type, @TaskID)
        END TRY
        BEGIN CATCH
        Set @Error = -137
                    Set @errormsg =  'Error inserting message: *' + @messageidPrime + 'LIS.HL7_IMPORT_LOG' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
                                 GOTO Err_Proc
        END CATCH

                ---- Prevent a problem record from being processed.

        Update dbo.ZZZ_HL7Data
        Set Processed = 6,
            StatusMessage = 'Problems: Stop processing record with issues.'
        Where MessageID = @MessageIDPrime

            If @@Error <> 0
	                   GoTo Err_Proc

END
      
              ----- Process the next HL7 Primary data record

	                      Set @TempSearchkey = @SearchKey


                Select Top 1 @Searchkey = rowid from LIS.TempHarvestToPrime
                Where SessionID = @SessionID
                  And rowid > @TempSearchkey
                Order by Rowid

END  ---(While)

                    ---- Copy every record processed into Master log tables

              ------ Create a copy of most recent ehr task record
BEGIN TRY
        Insert into LIS.TasksTempMaster
        Select rowid,sessionid,taskid, description,title,qcstate, formtype,category, container,assignedto, created, createdby, modified, modifiedby
               from LIS.TasksTemp Where SessionID = @SessionID

END TRY
BEGIN CATCH
Set @Error = -138
			Set @errormsg =  'Error inserting message: *' + @messageidPrime + '* into LIS.TASKSTempMaster' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
		    GOTO Err_Proc
END CATCH


			              ------ Create a copy of ClinpathRunsTemp
BEGIN TRY
         Insert into LIS.ClinPathRunsTempMaster
         Select rowid, sessionid, description,type, taskid, qcstate, participantid, date,
           servicerequested, chargetype, objectid, techname, techinitials, processdate, project,
           collectionmethod, method, tissue, createdby, modifiedby, formsort, remark,vet from LIS.ClinPathRunsTemp Where SessionID = @SessionID
END TRY
BEGIN CATCH
Set @Error = -129
			Set @errormsg =  'Error inserting message: *' + @messageidPrime + '* into LIS.CinpathRunsTempMaster' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
		    GOTO Err_Proc
END CATCH

                         ----Create a copy of ChemResultstemp table

If  (Select count(*) from LIS.ChemResultsTemp  Where SessionID = @SessionID) > 0
BEGIN
BEGIN TRY
        Insert into LIS.ChemResultsTempMaster
        Select rowid, sessionid, description, taskid, runid, qcstate, participantid, date, testid,
            result, units, performedby, createdby, modifiedby, processdate, objectid, formsort, qualresult, labvalueRange
        from LIS.ChemResultsTemp Where SessionID = @SessionID

END TRY
BEGIN CATCH
Set @Error = -139
			Set @errormsg =  'Error inserting message: *' + @messageidPrime + '* into LIS.ChemResultsTempMaster' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
		                 GOTO Err_Proc
END CATCH

END --(IF)
    
                     ----Create a copy of HematologyResultstemp table

If  (Select count(*) from LIS.HematologyResultsTemp  Where SessionID = @SessionID) > 0
BEGIN
BEGIN TRY
        Insert into LIS.HematologyResultsTempMaster
        Select rowid, sessionid, description, taskid, runid, qcstate, participantid, date, testid,
            result, units, performedby, createdby, modifiedby, processdate, objectid, formsort, qualresult, labvalueRange
        from LIS.HematologyResultsTemp  Where SessionID = @SessionID

END TRY
BEGIN CATCH
Set @Error = -141
			Set @errormsg =  'Error inserting message: *' + @messageidPrime + '* into LIS.HematologyResultsTempMaster' + CHAR(13)+CHAR(10) + ERROR_MESSAGE()
		                 GOTO Err_Proc
END CATCH
END  ----(IF)



No_Records:

 RETURN 0           


Err_Proc: 
                    -------Error Generated, Transfer process stopped

	 INSERT INTO LIS.HL7_IMPORT_LOG (MESSAGE_ID, VERIFIED_DATE, RESULT_STATUS, IMPORT_STATUS, PATIENT_ID, IMPORT_TEXT, ENTRY_DATE_TM,RUNID, SERVICENAME, TYPE, TASKID)
	VALUES (@messageIdPrime, @Date, @RecordStatus, @error, @animalid, @errorMsg, getdate(),@RunID, @servicename, @type, @TaskID) 


		---- Remove a problem record from being processed.

            Update dbo.ZZZ_HL7Data
            Set Processed = 6,
                StatusMessage = 'Problems: Stop processing record with issues.'
            Where MessageID = @MessageIDPrime

             RETURN @error


END

GO