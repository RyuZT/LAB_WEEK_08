package com.example.lab_week_08.worker

import android.content.Context
import androidx.work.Data
import androidx.work.Worker
import androidx.work.WorkerParameters

class SecondWorker(
    context: Context,
    workerParams: WorkerParameters
) : Worker(context, workerParams) {

    override fun doWork(): Result {
        // Get the input data from previous worker
        val id = inputData.getString(INPUT_DATA_ID)

        // Simulate a process delay (e.g., upload, computation, etc.)
        Thread.sleep(2000L)

        // Prepare output data
        val outputData = Data.Builder()
            .putString(OUTPUT_DATA_ID, "$id - processed by SecondWorker")
            .build()

        // Return success with output
        return Result.success(outputData)
    }

    companion object {
        const val INPUT_DATA_ID = "inId"
        const val OUTPUT_DATA_ID = "outId"
    }
}
