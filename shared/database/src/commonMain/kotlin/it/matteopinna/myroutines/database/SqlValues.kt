package it.matteopinna.myroutines.database

/** Vero come 1L, falso come 0L, per le colonne booleane di SQLite. */
fun Boolean.toLong(): Long = if (this) 1L else 0L
