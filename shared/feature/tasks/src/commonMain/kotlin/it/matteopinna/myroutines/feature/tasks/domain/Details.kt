package it.matteopinna.myroutines.feature.tasks.domain

fun Task.details() =
    TaskDetails(
        title,
        notes,
        priority,
        asap,
        dueDate,
        hardDeadline,
        plannedDate,
        estimateMinutes,
        projectId,
        categoryId,
        tier,
        context,
        energy,
        milestoneId,
        placeId,
        nextPlaceId,
        startDate,
        preferredDate,
        estimateMinMinutes,
        estimateMaxMinutes,
        opportunistic,
        difficulty,
    )
