package it.matteopinna.myroutines.database.backup

/** [child].[column] points at a row of [parent]; [required] when the column is NOT NULL. */
internal data class ForeignKey(
    val child: String,
    val column: String,
    val parent: String,
    val required: Boolean,
)

/** The file is not a backup, or does not match the schema it declares. */
internal class BackupFormatException(
    detail: String,
) : Exception(detail)
