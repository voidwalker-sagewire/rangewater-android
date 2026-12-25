# RangeWater format 1–4 archive wire contract. Gson reads/writes unannotated
# field names reflectively; generic list element signatures and the default
# constructors used by Gson must survive full-mode R8. Keep only wire DTOs.
-keepattributes Signature,InnerClasses,EnclosingMethod
-keep,allowoptimization class com.sagewire.rangewater.data.RangeWaterBackupData {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.data.RangeWaterBackupManifest {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.data.BackupRecordCounts {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.data.WaterPointEntity {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.data.PastureEntity {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.data.FenceJunctionEntity {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.data.PastureVertexEntity {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.data.WaterPastureAssignmentEntity {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.data.GateEntity {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.data.HerdEntity {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.data.CattleMovementEntity {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.data.GrazingCircuitEntity {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.data.GrazingCircuitPastureEntity {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.data.GrazingCircuitPastureRoleEntity {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.data.HerdGrazingCircuitAssignmentEntity {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.data.PastureForageObservationEntity {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.data.PaddockSplitPlanEntity {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.ui.map.DisplayPreferences {
    <fields>;
    <init>();
}

-keep,allowoptimization class com.sagewire.rangewater.data.PaddockPlanEntity {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.data.PaddockPlanNodeEntity {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.data.PaddockDividerEntity {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.data.PaddockDividerNodeRefEntity {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.data.PaddockRegionLabelEntity {
    <fields>;
    <init>();
}
-keep,allowoptimization class com.sagewire.rangewater.data.FieldRecordEntity {
    <fields>;
    <init>();
}

# Persisted enum strings are shared between Room, JSON and display preferences.
-keep,allowoptimization enum com.sagewire.rangewater.data.WaterSourceType { *; }
-keep,allowoptimization enum com.sagewire.rangewater.data.CountUnit { *; }
-keep,allowoptimization enum com.sagewire.rangewater.data.StockClass { *; }
-keep,allowoptimization enum com.sagewire.rangewater.data.HerdLocationKind { *; }
-keep,allowoptimization enum com.sagewire.rangewater.data.MovementStatus { *; }
-keep,allowoptimization enum com.sagewire.rangewater.data.SeasonalPastureRole { *; }
-keep,allowoptimization enum com.sagewire.rangewater.data.ForageStandType { *; }
-keep,allowoptimization enum com.sagewire.rangewater.data.ForageStandCondition { *; }
-keep,allowoptimization enum com.sagewire.rangewater.data.ForageCalibrationSource { *; }
-keep,allowoptimization enum com.sagewire.rangewater.ui.map.WaterCoverageMode { *; }
-keep,allowoptimization enum com.sagewire.rangewater.ui.map.SpatialCoverageScope { *; }

-keep,allowoptimization enum com.sagewire.rangewater.data.FieldRecordType { *; }
-keep,allowoptimization enum com.sagewire.rangewater.data.FieldTaskStatus { *; }
-keep,allowoptimization enum com.sagewire.rangewater.data.PaddockPlanNodeKind { *; }

# Room and MapLibre supply consumer rules. Do not suppress unresolved classes
# or blanket-keep the app/dependencies; investigate a concrete R8 failure.
