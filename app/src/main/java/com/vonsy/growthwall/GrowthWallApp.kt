package com.vonsy.growthwall

import android.app.Application
import com.vonsy.growthwall.data.db.GrowthDatabase
import com.vonsy.growthwall.data.repository.GrowthRepository
import com.vonsy.growthwall.data.standards.ReferenceCurveRepository

class GrowthWallApp : Application() {
    val database: GrowthDatabase by lazy { GrowthDatabase.getInstance(this) }
    val referenceCurves: ReferenceCurveRepository by lazy { ReferenceCurveRepository.fromContext(this) }
    val repository: GrowthRepository by lazy { GrowthRepository(database.growthDao(), referenceCurves) }
}
