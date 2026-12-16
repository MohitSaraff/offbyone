package com.example.offbyone.core.network

import java.io.InputStream
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.DecodeSequenceMode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeToSequence

class IndexStreamParser @Inject constructor(
    private val json: Json
) {
    @OptIn(ExperimentalSerializationApi::class)
    suspend fun parseIndexStream(
        inputStream: InputStream,
        batchSize: Int = 500,
        onBatch: suspend (List<ProblemSummaryDto>) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        var total = 0
        val batch = ArrayList<ProblemSummaryDto>(batchSize)
        json.decodeToSequence<ProblemSummaryDto>(
            stream = inputStream,
            format = DecodeSequenceMode.ARRAY_WRAPPED
        ).forEach { item ->
            batch.add(item)
            total++
            if (batch.size >= batchSize) {
                onBatch(batch.toList())
                batch.clear()
            }
        }
        if (batch.isNotEmpty()) {
            onBatch(batch.toList())
        }
        total
    }

    @OptIn(ExperimentalSerializationApi::class)
    suspend fun parseAll(inputStream: InputStream): List<ProblemSummaryDto> =
        withContext(Dispatchers.IO) {
            json.decodeToSequence<ProblemSummaryDto>(
                stream = inputStream,
                format = DecodeSequenceMode.ARRAY_WRAPPED
            ).toList()
        }
}
