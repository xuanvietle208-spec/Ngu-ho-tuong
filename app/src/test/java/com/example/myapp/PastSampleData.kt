package com.example.myapp

import com.example.myapp.data.SampleData

internal val pastSampleData = SampleData.copy(
    txns = SampleData.txns.map { txn ->
        txn.copy(day = 2024_00_00 + txn.day % 10_000)
    }
)
