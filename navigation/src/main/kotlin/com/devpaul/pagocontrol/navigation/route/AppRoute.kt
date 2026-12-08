package com.devpaul.pagocontrol.navigation.route

sealed interface AppRoute

sealed interface GraphRoute : AppRoute

sealed interface DestinationRoute : AppRoute
