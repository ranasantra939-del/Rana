package com.example.data

import kotlinx.coroutines.flow.Flow

class CalculationRepository(private val calculationDao: CalculationDao) {
    val allCalculations: Flow<List<CalculationEntity>> = calculationDao.getAllCalculations()

    suspend fun insert(calc: CalculationEntity) {
        calculationDao.insertCalculation(calc)
    }

    suspend fun deleteById(id: Int) {
        calculationDao.deleteCalculationById(id)
    }

    suspend fun clearAll() {
        calculationDao.clearHistory()
    }
}
