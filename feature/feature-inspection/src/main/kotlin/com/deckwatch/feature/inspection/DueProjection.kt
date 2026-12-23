package com.deckwatch.feature.inspection

import com.deckwatch.core.common.due.EquipmentTask
import com.deckwatch.core.common.due.RecordedCompletions
import com.deckwatch.core.model.Deck
import com.deckwatch.core.model.Equipment
import com.deckwatch.core.model.EquipmentGroup
import com.deckwatch.core.model.EquipmentType
import com.deckwatch.core.model.PerformedBy
import com.deckwatch.core.model.TaskDefinition
import com.deckwatch.core.model.TaskInstance

/**
 * Joins open task instances to the equipment, deck and task they belong to — §12.
 *
 * One function, used by both the work list and the Today brief, so "4 jobs late" on one screen can
 * never be a different four on the other.
 */
object DueProjection {

    @Suppress("LongParameterList") // One join point; every argument is a distinct table.
    fun rows(
        instances: List<TaskInstance>,
        equipment: List<Equipment>,
        decks: List<Deck>,
        definitions: List<TaskDefinition>,
        types: List<EquipmentType>,
        completed: Set<EquipmentTask>,
        todayEpochDay: Long,
        certExpiry: Long?,
    ): List<DueRow> {
        val decksById = decks.associateBy { it.id }
        val equipmentById = equipment.associateBy { it.id }
        val definitionsByKey = definitions.associateBy { it.key }
        val typesByKey = types.associateBy { it.typeKey }
        // Attributes are JSON, so each item is parsed once however many jobs it carries.
        val tasksByItem = instances.groupBy({ it.equipmentId }, { it.taskKey })
        val recordedByItem = equipmentById.mapValues { (id, item) ->
            RecordedCompletions.of(item.attributesJson, tasksByItem[id].orEmpty(), todayEpochDay).keys
        }
        return instances.mapNotNull { instance ->
            val item = equipmentById[instance.equipmentId] ?: return@mapNotNull null
            val definition = definitionsByKey[instance.taskKey]
            val type = typesByKey[item.typeKey]
            DueRow(
                instanceId = instance.id,
                equipmentId = item.id,
                tag = item.tag,
                symbolKey = item.symbolKey,
                deckId = item.deckId,
                deckShortName = item.deckId?.let(decksById::get).shortName(),
                zoneId = item.zoneId,
                taskKey = instance.taskKey,
                taskTitle = definition?.title() ?: LocalisedText(instance.taskKey),
                equipmentTypeName = type?.let { LocalisedText(it.nameEn, it.nameTr) } ?: LocalisedText.Empty,
                dueDate = instance.dueDate,
                dayDelta = instance.dueDate - todayEpochDay,
                status = instance.status,
                performedBy = definition?.performedBy ?: PerformedBy.SHIP_STAFF,
                condition = item.condition,
                group = type?.group ?: EquipmentGroup.OTHER,
                hasRecord = EquipmentTask(item.id, instance.taskKey) in completed ||
                    instance.taskKey in recordedByItem.getValue(item.id),
                windowCloses = instance.windowCloses,
                segment = DueBucketing.segmentOf(instance, todayEpochDay, certExpiry),
            )
        }
    }
}
