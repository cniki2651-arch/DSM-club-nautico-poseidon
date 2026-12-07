package com.dsm.clubnauticoposeidon.data.repository

interface DatabaseSeederRepository {
    suspend fun ejecutarSeeder(): Result<Map<String, Int>>
}
