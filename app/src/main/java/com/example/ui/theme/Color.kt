package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf

// --- Artistic Flair Theme Design Tokens ---

// Core Palette (Dynamic Mutable States)
var ArtistBg by mutableStateOf(Color(0xFFFCF8F6))         // Soft warm ceramic cream
var ArtistInk by mutableStateOf(Color(0xFF1D1B1E))        // Crisp dark text ink
var ArtistPlum by mutableStateOf(Color(0xFF6E5468))       // Deeper plum primary tone
var ArtistSlate by mutableStateOf(Color(0xFF49454F))      // Elegant cool slate secondary text
var ArtistBorder by mutableStateOf(Color(0xFFE7E0EC))     // Soft border and styling outlines
var ArtistSurface by mutableStateOf(Color(0xFFF3EDF7))    // Minimal active background surfaces

// Light Pastel Backdrops
var ArtistPink by mutableStateOf(Color(0xFFFFD8E4))       // Beautiful sweet pink card background
var ArtistPinkAccent by mutableStateOf(Color(0xFFFFB2C5)) // Bright active pink highlights
var ArtistLavender by mutableStateOf(Color(0xFFE8DEF8))   // Dreamy cozy lavender background
var ArtistLavenderAccent by mutableStateOf(Color(0xFFD0BCFF)) // Deep active lavender indicators/buttons
var ArtistActiveText by mutableStateOf(Color(0xFF21005D)) // Deep rich active text/FAB container color

// Legacy mapping support ensuring all components compile beautifully
val CocoaDark = ArtistInk
val CocoaMedium = ArtistSlate
val CocoaLight = ArtistBorder
val WarmVanillaMilk = ArtistBg
val CozyVanillaCream = Color(0xFFFFFFFF)

val CoralPrimary = ArtistPlum
val SageSecondary = ArtistLavenderAccent
val ApricotTertiary = ArtistPink

val StickyPink = ArtistPink
val StickyOrange = Color(0xFFFFE5B4)
val StickyYellow = Color(0xFFFFFCA2)
val StickyGreen = Color(0xFFC4F5C9)
val StickyBlue = Color(0xFFB7E2FC)
val StickyPurple = ArtistLavender
