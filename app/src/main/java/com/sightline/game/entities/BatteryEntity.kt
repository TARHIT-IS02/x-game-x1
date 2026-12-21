package com.sightline.game.entities

import com.sightline.game.core.Vec3

class BatteryEntity(
    val id: String,
    val pos: Vec3,
    val isDuplicate: Boolean = false,
    var held: Boolean = false,
    var visible: Boolean = true
)
