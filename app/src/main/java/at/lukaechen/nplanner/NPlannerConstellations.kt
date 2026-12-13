package at.lukaechen.nplanner

import androidx.compose.ui.geometry.Offset

// Generated data. Constellation figures (which stars are joined): the official IAU figures (IAU / Sky & Telescope,
// R. Sinnott, R. Fienberg, A. MacRobert) as published in Stellarium's "modern_iau" sky culture,
// https://github.com/Stellarium/stellarium/tree/master/skycultures/modern_iau, licensed CC BY-SA 4.0
// (https://creativecommons.org/licenses/by-sa/4.0/). This file is a derived work and is shared under CC BY-SA 4.0.
// Star positions and magnitudes (Hipparcos): d3-celestial stars.8.json, https://github.com/ofrohn/d3-celestial,
// Copyright (c) 2015, Olaf Frohn, BSD 3-Clause License: Redistribution and use in source and binary forms, with or
// without modification, are permitted provided that the following conditions are met: 1. Redistributions of source
// code must retain the above copyright notice, this list of conditions and the following disclaimer.
// 2. Redistributions in binary form must reproduce the above copyright notice, this list of conditions and the
// following disclaimer in the documentation and/or other materials provided with the distribution. 3. Neither the
// name of the copyright holder nor the names of its contributors may be used to endorse or promote products derived
// from this software without specific prior written permission. THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS
// AND CONTRIBUTORS "AS IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
// WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT
// HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
// ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE.
// Stars are projected (gnomonic, around each figure's centre, north up, east left) into a 2.2:1 box;
// order = lighting order along the lines.

/**
 * A constellation: stars in lighting order (x, y in 0..1 of a 2.2:1 box), their brightness
 * (0 = magnitude 6, 1 = Sirius) and the lines between them.
 */
internal class NpConstellation(val name: Int, val stars: List<Offset>, val brightness: FloatArray, val lines: List<Pair<Int, Int>>)

private fun c(name: Int, xy: FloatArray, brightness: FloatArray, lines: IntArray) = NpConstellation(name,
    List(xy.size / 2) { Offset(xy[it * 2], xy[it * 2 + 1]) }, brightness, List(lines.size / 2) { lines[it * 2] to lines[it * 2 + 1] })

/** All 88 IAU constellations with their official figures, sorted by German name. */
internal val npConstellations: List<NpConstellation> = listOf(
    c(R.string.np_90889866f64b, // Achterdeck (Pup)
        floatArrayOf(0.359f, 0.000f, 0.389f, 0.519f, 0.423f, 0.013f, 0.381f, 0.770f, 0.427f, 0.049f, 0.459f, 0.077f, 0.443f, 0.149f, 0.471f, 0.130f, 0.525f, 0.420f, 0.630f, 0.651f, 0.641f, 1.000f),
        floatArrayOf(0.42f, 0.51f, 0.35f, 0.57f, 0.21f, 0.29f, 0.27f, 0.18f, 0.44f, 0.38f, 0.88f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 4, 2, 5, 4, 6, 5, 7, 6, 7, 7, 8, 8, 9, 9, 10)),
    c(R.string.np_48cee5d1d320, // Adler (Aql)
        floatArrayOf(0.308f, 0.762f, 0.411f, 0.675f, 0.496f, 0.784f, 0.556f, 0.576f, 0.660f, 0.958f, 0.445f, 0.221f, 0.662f, 0.061f, 0.686f, 1.000f, 0.421f, 0.303f, 0.692f, 0.000f, 0.396f, 0.419f),
        floatArrayOf(0.37f, 0.28f, 0.22f, 0.35f, 0.34f, 0.44f, 0.40f, 0.26f, 0.70f, 0.26f, 0.31f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 4, 3, 4, 3, 5, 3, 6, 4, 6, 4, 7, 5, 8, 6, 9, 8, 10)),
    c(R.string.np_6d77294dfed4, // Altar (Ara)
        floatArrayOf(0.262f, 0.068f, 0.497f, 0.000f, 0.544f, 0.521f, 0.705f, 0.314f, 0.701f, 0.576f, 0.738f, 0.869f, 0.517f, 1.000f, 0.544f, 0.599f),
        floatArrayOf(0.31f, 0.42f, 0.42f, 0.26f, 0.38f, 0.30f, 0.32f, 0.36f),
        intArrayOf(0, 1, 1, 2, 1, 3, 3, 4, 4, 5, 5, 6, 6, 7)),
    c(R.string.np_1a123310dd34, // Andromeda (And)
        floatArrayOf(0.206f, 0.200f, 0.372f, 0.522f, 0.420f, 0.421f, 0.477f, 0.713f, 0.487f, 0.605f, 0.445f, 0.326f, 0.480f, 0.773f, 0.594f, 0.774f, 0.671f, 0.210f, 0.391f, 0.083f, 0.444f, 0.969f, 0.661f, 0.173f, 0.794f, 0.187f, 0.310f, 0.000f, 0.404f, 1.000f, 0.664f, 0.088f),
        floatArrayOf(0.52f, 0.52f, 0.29f, 0.36f, 0.22f, 0.20f, 0.22f, 0.52f, 0.23f, 0.23f, 0.26f, 0.25f, 0.32f, 0.32f, 0.21f, 0.29f),
        intArrayOf(0, 1, 1, 2, 1, 3, 1, 4, 2, 5, 3, 4, 3, 6, 3, 7, 4, 8, 5, 9, 6, 10, 8, 11, 8, 12, 9, 13, 10, 14, 11, 15)),
    c(R.string.np_11a6fd493331, // Becher (Crt)
        floatArrayOf(0.267f, 0.571f, 0.362f, 0.657f, 0.526f, 0.602f, 0.572f, 0.381f, 0.632f, 1.000f, 0.529f, 0.081f, 0.733f, 0.659f, 0.425f, 0.000f),
        floatArrayOf(0.11f, 0.17f, 0.26f, 0.33f, 0.21f, 0.16f, 0.26f, 0.17f),
        intArrayOf(0, 1, 1, 2, 2, 3, 2, 4, 3, 5, 3, 6, 4, 6, 5, 7)),
    c(R.string.np_cfad817e27ec, // Bildhauer (Scl)
        floatArrayOf(0.000f, 0.222f, 0.710f, 0.002f, 1.000f, 0.481f, 0.849f, 0.998f),
        floatArrayOf(0.23f, 0.19f, 0.21f, 0.22f),
        intArrayOf(0, 1, 1, 2, 2, 3)),
    c(R.string.np_f410aa207984, // Bärenhüter (Boo)
        floatArrayOf(0.384f, 0.474f, 0.424f, 0.300f, 0.456f, 0.644f, 0.490f, 0.361f, 0.534f, 0.851f, 0.490f, 0.562f, 0.523f, 0.158f, 0.460f, 1.000f, 0.593f, 0.867f, 0.505f, 0.000f, 0.527f, 0.000f, 0.616f, 0.891f),
        floatArrayOf(0.34f, 0.33f, 0.49f, 0.39f, 0.81f, 0.32f, 0.24f, 0.30f, 0.44f, 0.26f, 0.20f, 0.20f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 4, 3, 5, 3, 6, 4, 5, 4, 7, 4, 8, 6, 9, 6, 10, 8, 11, 9, 10)),
    c(R.string.np_be0ff84076e8, // Chamäleon (Cha)
        floatArrayOf(0.000f, 0.611f, 0.039f, 0.365f, 0.349f, 0.676f, 0.390f, 0.324f, 1.000f, 0.468f),
        floatArrayOf(0.23f, 0.15f, 0.21f, 0.25f, 0.26f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 3, 3, 4)),
    c(R.string.np_0389b971edd5, // Chemischer Ofen (For)
        floatArrayOf(0.000f, 0.261f, 0.344f, 0.739f, 1.000f, 0.324f),
        floatArrayOf(0.29f, 0.21f, 0.18f),
        intArrayOf(0, 1, 1, 2)),
    c(R.string.np_8ebdc56e9695, // Delphin (Del)
        floatArrayOf(0.346f, 0.000f, 0.418f, 0.219f, 0.505f, 0.045f, 0.553f, 0.318f, 0.654f, 1.000f),
        floatArrayOf(0.23f, 0.21f, 0.30f, 0.31f, 0.26f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 3, 3, 4)),
    c(R.string.np_e982c781c8f4, // Drache (Dra)
        floatArrayOf(0.257f, 0.321f, 0.272f, 0.443f, 0.328f, 0.843f, 0.350f, 0.410f, 0.302f, 1.000f, 0.362f, 0.911f, 0.356f, 0.371f, 0.418f, 0.612f, 0.359f, 0.999f, 0.485f, 0.733f, 0.527f, 0.808f, 0.588f, 0.761f, 0.671f, 0.485f, 0.700f, 0.167f, 0.743f, 0.000f),
        floatArrayOf(0.29f, 0.39f, 0.30f, 0.24f, 0.50f, 0.15f, 0.33f, 0.38f, 0.43f, 0.44f, 0.27f, 0.36f, 0.31f, 0.29f, 0.29f),
        intArrayOf(0, 1, 1, 2, 1, 3, 2, 4, 2, 5, 3, 6, 3, 7, 4, 8, 5, 8, 7, 9, 9, 10, 10, 11, 11, 12, 12, 13, 13, 14)),
    c(R.string.np_9f0dc157a505, // Dreieck (Tri)
        floatArrayOf(0.281f, 0.207f, 0.419f, 0.000f, 0.719f, 1.000f),
        floatArrayOf(0.26f, 0.40f, 0.34f),
        intArrayOf(0, 1, 0, 2, 1, 2)),
    c(R.string.np_ad2b6962c1aa, // Eidechse (Lac)
        floatArrayOf(0.423f, 0.545f, 0.478f, 0.628f, 0.486f, 0.313f, 0.531f, 0.393f, 0.577f, 0.862f, 0.478f, 0.135f, 0.512f, 0.191f, 0.566f, 1.000f, 0.516f, 0.000f),
        floatArrayOf(0.20f, 0.20f, 0.22f, 0.19f, 0.20f, 0.30f, 0.19f, 0.25f, 0.21f),
        intArrayOf(0, 1, 0, 2, 1, 3, 1, 4, 2, 3, 2, 5, 2, 6, 4, 7, 5, 8, 6, 8)),
    c(R.string.np_da8d0a9cc485, // Einhorn (Mon)
        floatArrayOf(0.166f, 0.663f, 0.334f, 1.000f, 0.506f, 0.529f, 0.643f, 0.383f, 0.753f, 0.863f, 0.729f, 0.131f, 0.782f, 0.271f, 0.834f, 0.826f, 0.683f, 0.000f),
        floatArrayOf(0.22f, 0.27f, 0.25f, 0.20f, 0.30f, 0.20f, 0.21f, 0.27f, 0.18f),
        intArrayOf(0, 1, 0, 2, 2, 3, 2, 4, 3, 5, 3, 6, 4, 7, 5, 6, 5, 8)),
    c(R.string.np_f377e8efb262, // Eridanus (Eri)
        floatArrayOf(0.340f, 0.038f, 0.386f, 0.000f, 0.405f, 0.001f, 0.456f, 0.063f, 0.484f, 0.176f, 0.505f, 0.152f, 0.510f, 0.113f, 0.529f, 0.107f, 0.597f, 0.100f, 0.617f, 0.187f, 0.611f, 0.265f, 0.578f, 0.341f, 0.551f, 0.309f, 0.527f, 0.306f, 0.505f, 0.332f, 0.494f, 0.354f, 0.484f, 0.345f, 0.433f, 0.445f, 0.430f, 0.459f, 0.451f, 0.510f, 0.460f, 0.504f, 0.503f, 0.537f, 0.521f, 0.603f, 0.545f, 0.652f, 0.576f, 0.611f, 0.602f, 0.611f, 0.600f, 0.663f, 0.613f, 0.757f, 0.649f, 0.860f, 0.660f, 1.000f),
        floatArrayOf(0.43f, 0.27f, 0.28f, 0.26f, 0.40f, 0.21f, 0.33f, 0.30f, 0.28f, 0.23f, 0.20f, 0.26f, 0.31f, 0.23f, 0.24f, 0.18f, 0.18f, 0.20f, 0.29f, 0.27f, 0.33f, 0.24f, 0.19f, 0.23f, 0.42f, 0.25f, 0.17f, 0.23f, 0.31f, 0.74f),
        intArrayOf(0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8, 8, 9, 9, 10, 10, 11, 11, 12, 12, 13, 13, 14, 14, 15, 15, 16, 16, 17, 17, 18, 18, 19, 19, 20, 20, 21, 21, 22, 22, 23, 23, 24, 24, 25, 25, 26, 26, 27, 27, 28, 28, 29)),
    c(R.string.np_dc530c473088, // Fische (Psc)
        floatArrayOf(0.170f, 0.944f, 0.247f, 0.722f, 0.260f, 0.852f, 0.306f, 0.515f, 0.412f, 0.776f, 0.378f, 0.201f, 0.466f, 0.788f, 0.358f, 0.101f, 0.388f, 0.000f, 0.654f, 0.809f, 0.732f, 0.847f, 0.726f, 0.982f, 0.780f, 0.817f, 0.790f, 1.000f, 0.830f, 0.925f),
        floatArrayOf(0.29f, 0.23f, 0.21f, 0.32f, 0.23f, 0.18f, 0.21f, 0.17f, 0.20f, 0.26f, 0.25f, 0.20f, 0.23f, 0.14f, 0.31f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 4, 3, 5, 4, 6, 5, 7, 5, 8, 6, 9, 7, 8, 9, 10, 10, 11, 10, 12, 11, 13, 12, 14, 13, 14)),
    c(R.string.np_4e14ac16444f, // Fliege (Mus)
        floatArrayOf(0.189f, 0.920f, 0.280f, 0.212f, 0.402f, 1.000f, 0.360f, 0.407f, 0.522f, 0.176f, 0.811f, 0.000f),
        floatArrayOf(0.32f, 0.39f, 0.29f, 0.44f, 0.26f, 0.32f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 3, 3, 4, 4, 5)),
    c(R.string.np_db2617ffa115, // Fliegender Fisch (Vol)
        floatArrayOf(0.002f, 0.182f, 0.347f, 0.000f, 0.525f, 0.500f, 0.980f, 0.444f, 0.998f, 1.000f),
        floatArrayOf(0.27f, 0.30f, 0.22f, 0.27f, 0.30f),
        intArrayOf(0, 1, 0, 2, 1, 2, 2, 3, 2, 4, 3, 4)),
    c(R.string.np_f2b66eed9c11, // Fuchs (Vul)
        floatArrayOf(0.000f, 0.614f, 1.000f, 0.386f),
        floatArrayOf(0.19f, 0.21f),
        intArrayOf(0, 1)),
    c(R.string.np_b7a0c5a0f2ca, // Fuhrmann (Aur)
        floatArrayOf(0.389f, 0.654f, 0.404f, 0.361f, 0.504f, 1.000f, 0.420f, 0.000f, 0.534f, 0.333f, 0.611f, 0.814f, 0.569f, 0.511f, 0.581f, 0.411f, 0.582f, 0.516f),
        floatArrayOf(0.45f, 0.55f, 0.58f, 0.30f, 0.79f, 0.44f, 0.38f, 0.40f, 0.31f),
        intArrayOf(0, 1, 0, 2, 1, 3, 1, 4, 2, 5, 3, 4, 4, 6, 4, 7, 5, 6, 6, 8, 7, 8)),
    c(R.string.np_52ab7ed8642e, // Füllen (Equ)
        floatArrayOf(0.437f, 1.000f, 0.468f, 0.026f, 0.563f, 0.000f),
        floatArrayOf(0.28f, 0.20f, 0.17f),
        intArrayOf(0, 1, 1, 2)),
    c(R.string.np_70dd942bcb5b, // Giraffe (Cam)
        floatArrayOf(0.344f, 0.328f, 0.356f, 0.000f, 0.472f, 0.503f, 0.448f, 0.731f, 0.565f, 0.289f, 0.456f, 1.000f, 0.589f, 0.510f, 0.656f, 0.699f),
        floatArrayOf(0.17f, 0.19f, 0.23f, 0.26f, 0.19f, 0.21f, 0.21f, 0.24f),
        intArrayOf(0, 1, 0, 2, 2, 3, 2, 4, 3, 5, 4, 6, 6, 7)),
    c(R.string.np_98c61aa9f9d2, // Goldfisch (Dor)
        floatArrayOf(0.283f, 0.823f, 0.330f, 1.000f, 0.356f, 0.756f, 0.463f, 0.384f, 0.611f, 0.228f, 0.717f, 0.000f),
        floatArrayOf(0.18f, 0.22f, 0.30f, 0.17f, 0.36f, 0.23f),
        intArrayOf(0, 1, 0, 2, 1, 2, 2, 3, 2, 4, 3, 4, 4, 5)),
    c(R.string.np_611ebc3e4013, // Grabstichel (Cae)
        floatArrayOf(0.344f, 0.000f, 0.563f, 0.166f, 0.575f, 0.666f, 0.656f, 1.000f),
        floatArrayOf(0.19f, 0.13f, 0.21f, 0.12f),
        intArrayOf(0, 1, 1, 2, 2, 3)),
    c(R.string.np_666afa156180, // Großer Bär (UMa)
        floatArrayOf(0.190f, 0.239f, 0.282f, 0.154f, 0.343f, 0.186f, 0.416f, 0.212f, 0.445f, 0.326f, 0.543f, 0.120f, 0.447f, 0.499f, 0.545f, 0.274f, 0.679f, 0.034f, 0.493f, 0.950f, 0.525f, 0.610f, 0.663f, 0.167f, 0.784f, 0.000f, 0.492f, 1.000f, 0.639f, 0.688f, 0.721f, 0.352f, 0.649f, 0.643f, 0.805f, 0.431f, 0.810f, 0.398f),
        floatArrayOf(0.55f, 0.50f, 0.57f, 0.36f, 0.48f, 0.56f, 0.31f, 0.49f, 0.31f, 0.33f, 0.40f, 0.30f, 0.35f, 0.29f, 0.39f, 0.38f, 0.34f, 0.32f, 0.38f),
        intArrayOf(0, 1, 1, 2, 2, 3, 3, 4, 3, 5, 4, 6, 4, 7, 5, 7, 5, 8, 6, 9, 6, 10, 7, 11, 8, 11, 8, 12, 9, 13, 10, 14, 11, 12, 11, 15, 14, 16, 15, 17, 17, 18)),
    c(R.string.np_6132b192fc60, // Großer Hund (CMa)
        floatArrayOf(0.317f, 1.000f, 0.406f, 0.823f, 0.463f, 0.969f, 0.544f, 0.270f, 0.489f, 0.694f, 0.476f, 0.288f, 0.683f, 0.349f, 0.595f, 0.417f, 0.428f, 0.208f, 0.488f, 0.000f),
        floatArrayOf(0.47f, 0.56f, 0.60f, 0.99f, 0.28f, 0.22f, 0.54f, 0.27f, 0.25f, 0.26f),
        intArrayOf(0, 1, 1, 2, 1, 3, 2, 4, 3, 5, 3, 6, 4, 7, 5, 8, 5, 9, 6, 7, 8, 9)),
    c(R.string.np_28ee953503ea, // Haar der Berenike (Com)
        floatArrayOf(0.294f, 0.050f, 0.300f, 1.000f, 0.706f, 0.000f),
        floatArrayOf(0.24f, 0.22f, 0.22f),
        intArrayOf(0, 1, 0, 2)),
    c(R.string.np_5e825538803e, // Hase (Lep)
        floatArrayOf(0.156f, 0.218f, 0.268f, 0.130f, 0.335f, 0.832f, 0.379f, 0.194f, 0.412f, 0.993f, 0.542f, 0.506f, 0.592f, 0.814f, 0.769f, 0.344f, 0.844f, 1.000f, 0.695f, 0.022f, 0.770f, 0.000f),
        floatArrayOf(0.18f, 0.31f, 0.30f, 0.33f, 0.32f, 0.46f, 0.43f, 0.36f, 0.37f, 0.23f, 0.22f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 4, 3, 5, 4, 6, 5, 6, 5, 7, 6, 8, 7, 8, 7, 9, 7, 10)),
    c(R.string.np_0c2ae4b32410, // Herkules (Her)
        floatArrayOf(0.326f, 0.477f, 0.355f, 0.471f, 0.385f, 0.521f, 0.428f, 0.573f, 0.472f, 0.613f, 0.468f, 0.913f, 0.513f, 0.446f, 0.603f, 0.703f, 0.476f, 0.283f, 0.564f, 0.425f, 0.630f, 0.767f, 0.455f, 0.271f, 0.556f, 0.223f, 0.625f, 0.920f, 0.372f, 0.249f, 0.575f, 0.120f, 0.604f, 1.000f, 0.425f, 0.011f, 0.604f, 0.000f, 0.631f, 0.032f, 0.674f, 0.088f),
        floatArrayOf(0.29f, 0.31f, 0.34f, 0.21f, 0.38f, 0.43f, 0.28f, 0.43f, 0.38f, 0.43f, 0.30f, 0.25f, 0.34f, 0.19f, 0.29f, 0.24f, 0.15f, 0.29f, 0.28f, 0.24f, 0.19f),
        intArrayOf(0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 4, 6, 5, 7, 6, 8, 6, 9, 7, 9, 7, 10, 8, 11, 8, 12, 9, 12, 10, 13, 11, 14, 12, 15, 13, 16, 14, 17, 15, 18, 18, 19, 19, 20)),
    c(R.string.np_d2da8ed302f0, // Inder (Ind)
        floatArrayOf(0.246f, 0.746f, 0.468f, 0.546f, 0.615f, 1.000f, 0.754f, 0.000f, 0.694f, 0.414f),
        floatArrayOf(0.21f, 0.21f, 0.31f, 0.39f, 0.20f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 4, 3, 4)),
    c(R.string.np_fb3f2da41f6d, // Jagdhunde (CVn)
        floatArrayOf(0.181f, 1.000f, 0.819f, 0.000f),
        floatArrayOf(0.41f, 0.23f),
        intArrayOf(0, 1)),
    c(R.string.np_6eedab3d675f, // Jungfrau (Vir)
        floatArrayOf(0.018f, 0.402f, 0.269f, 0.424f, 0.409f, 0.521f, 0.191f, 0.774f, 0.679f, 0.560f, 0.037f, 0.770f, 0.535f, 0.742f, 0.608f, 0.343f, 0.793f, 0.525f, 0.458f, 1.000f, 0.575f, 0.000f, 0.873f, 0.086f, 0.954f, 0.411f, 0.982f, 0.181f),
        floatArrayOf(0.30f, 0.24f, 0.35f, 0.26f, 0.43f, 0.28f, 0.22f, 0.35f, 0.28f, 0.67f, 0.42f, 0.25f, 0.32f, 0.26f),
        intArrayOf(0, 1, 1, 2, 2, 3, 2, 4, 3, 5, 4, 6, 4, 7, 4, 8, 6, 9, 7, 10, 8, 11, 8, 12, 11, 13, 12, 13)),
    c(R.string.np_9138ab02b027, // Kassiopeia (Cas)
        floatArrayOf(0.131f, 0.000f, 0.297f, 0.510f, 0.509f, 0.469f, 0.644f, 1.000f, 0.869f, 0.593f),
        floatArrayOf(0.35f, 0.45f, 0.51f, 0.50f, 0.50f),
        intArrayOf(0, 1, 1, 2, 2, 3, 3, 4)),
    c(R.string.np_5c4cfcd37e09, // Kepheus (Cep)
        floatArrayOf(0.346f, 0.560f, 0.348f, 0.000f, 0.363f, 0.928f, 0.505f, 0.391f, 0.412f, 0.949f, 0.543f, 0.745f, 0.398f, 1.000f, 0.486f, 0.927f, 0.625f, 0.746f, 0.654f, 0.672f),
        floatArrayOf(0.33f, 0.37f, 0.26f, 0.37f, 0.35f, 0.47f, 0.24f, 0.24f, 0.35f, 0.24f),
        intArrayOf(0, 1, 0, 2, 0, 3, 1, 3, 2, 4, 3, 5, 4, 6, 5, 7, 5, 8, 6, 7, 8, 9)),
    c(R.string.np_e2271f878ed0, // Kiel des Schiffs (Car)
        floatArrayOf(0.070f, 0.576f, 0.071f, 0.645f, 0.110f, 0.540f, 0.103f, 0.724f, 0.182f, 0.633f, 0.171f, 0.772f, 0.218f, 0.600f, 0.257f, 1.000f, 0.372f, 0.482f, 0.368f, 0.971f, 0.476f, 0.292f, 0.517f, 0.542f, 0.930f, 0.623f, 0.636f, 0.295f, 0.634f, 0.000f),
        floatArrayOf(0.28f, 0.19f, 0.30f, 0.18f, 0.36f, 0.43f, 0.35f, 0.36f, 0.51f, 0.58f, 0.54f, 0.55f, 0.88f, 0.34f, 0.57f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 4, 3, 5, 4, 5, 4, 6, 5, 7, 6, 8, 7, 9, 8, 10, 8, 11, 9, 12, 11, 13, 13, 14)),
    c(R.string.np_9d53fe953991, // Kleine Männliche Wasserschlange (Hyi)
        floatArrayOf(0.339f, 0.821f, 0.484f, 0.419f, 0.661f, 1.000f, 0.550f, 0.000f),
        floatArrayOf(0.37f, 0.26f, 0.42f, 0.42f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 3)),
    c(R.string.np_6090022206dc, // Kleiner Bär (UMi)
        floatArrayOf(0.430f, 0.450f, 0.443f, 0.203f, 0.482f, 0.688f, 0.474f, 0.000f, 0.433f, 0.789f, 0.570f, 0.858f, 0.527f, 1.000f),
        floatArrayOf(0.24f, 0.22f, 0.23f, 0.54f, 0.14f, 0.52f, 0.40f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 4, 2, 5, 4, 6, 5, 6)),
    c(R.string.np_1d1889e80a9d, // Kleiner Hund (CMi)
        floatArrayOf(0.276f, 1.000f, 0.724f, 0.000f),
        floatArrayOf(0.75f, 0.41f),
        intArrayOf(0, 1)),
    c(R.string.np_a611216a82b4, // Kleiner Löwe (LMi)
        floatArrayOf(0.000f, 0.612f, 0.330f, 0.313f, 0.351f, 0.710f, 0.586f, 0.511f, 1.000f, 0.290f),
        floatArrayOf(0.29f, 0.24f, 0.17f, 0.20f, 0.19f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 3, 3, 4)),
    c(R.string.np_419b8e200bd2, // Kranich (Gru)
        floatArrayOf(0.329f, 1.000f, 0.380f, 0.894f, 0.400f, 0.604f, 0.466f, 0.381f, 0.572f, 0.608f, 0.596f, 0.132f, 0.671f, 0.000f),
        floatArrayOf(0.25f, 0.33f, 0.52f, 0.27f, 0.57f, 0.20f, 0.40f),
        intArrayOf(0, 1, 1, 2, 2, 3, 2, 4, 3, 4, 3, 5, 5, 6)),
    c(R.string.np_2422f888684a, // Krebs (Cnc)
        floatArrayOf(0.380f, 0.863f, 0.459f, 0.545f, 0.466f, 0.376f, 0.620f, 1.000f, 0.449f, 0.000f),
        floatArrayOf(0.23f, 0.27f, 0.18f, 0.33f, 0.26f),
        intArrayOf(0, 1, 1, 2, 1, 3, 2, 4)),
    c(R.string.np_f6a9b41905c4, // Kreuz des Südens (Cru)
        floatArrayOf(0.342f, 0.442f, 0.658f, 0.282f, 0.500f, 0.000f, 0.541f, 1.000f),
        floatArrayOf(0.63f, 0.43f, 0.59f, 0.70f),
        intArrayOf(0, 1, 2, 3)),
    c(R.string.np_aa42154f035e, // Leier (Lyr)
        floatArrayOf(0.355f, 1.000f, 0.420f, 0.398f, 0.477f, 0.907f, 0.546f, 0.297f, 0.551f, 0.000f, 0.645f, 0.123f),
        floatArrayOf(0.37f, 0.24f, 0.33f, 0.22f, 0.18f, 0.80f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 3, 3, 4, 3, 5, 4, 5)),
    c(R.string.np_4dc660958793, // Luchs (Lyn)
        floatArrayOf(0.271f, 1.000f, 0.286f, 0.914f, 0.330f, 0.865f, 0.355f, 0.751f, 0.468f, 0.713f, 0.616f, 0.466f, 0.651f, 0.097f, 0.729f, 0.000f),
        floatArrayOf(0.38f, 0.29f, 0.19f, 0.27f, 0.23f, 0.19f, 0.22f, 0.21f),
        intArrayOf(0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7)),
    c(R.string.np_13a9f1a46c76, // Luftpumpe (Ant)
        floatArrayOf(0.000f, 0.901f, 0.327f, 0.099f, 1.000f, 0.780f),
        floatArrayOf(0.19f, 0.23f, 0.20f),
        intArrayOf(0, 1, 1, 2)),
    c(R.string.np_93fff2671396, // Löwe (Leo)
        floatArrayOf(0.126f, 0.556f, 0.320f, 0.543f, 0.327f, 0.299f, 0.260f, 0.775f, 0.667f, 0.488f, 0.601f, 0.346f, 0.268f, 1.000f, 0.665f, 0.717f, 0.770f, 0.142f, 0.616f, 0.177f, 0.732f, 0.040f, 0.844f, 0.166f, 0.874f, 0.000f),
        floatArrayOf(0.51f, 0.36f, 0.46f, 0.27f, 0.34f, 0.53f, 0.26f, 0.62f, 0.40f, 0.34f, 0.28f, 0.22f, 0.20f),
        intArrayOf(0, 1, 0, 2, 1, 2, 1, 3, 1, 4, 2, 5, 3, 6, 4, 5, 4, 7, 4, 8, 5, 9, 8, 10, 8, 11, 9, 10, 10, 12, 11, 12)),
    c(R.string.np_a58670f0b086, // Maler (Pic)
        floatArrayOf(0.340f, 1.000f, 0.632f, 0.453f, 0.660f, 0.000f),
        floatArrayOf(0.37f, 0.20f, 0.29f),
        intArrayOf(0, 1, 1, 2)),
    c(R.string.np_2fea3a361966, // Mikroskop (Mic)
        floatArrayOf(0.342f, 0.000f, 0.658f, 1.000f),
        floatArrayOf(0.00f, 0.15f),
        intArrayOf(0, 1)),
    c(R.string.np_b70f008b1519, // Netz (Ret)
        floatArrayOf(0.349f, 0.000f, 0.380f, 0.569f, 0.530f, 0.373f, 0.651f, 1.000f),
        floatArrayOf(0.21f, 0.36f, 0.19f, 0.29f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 3)),
    c(R.string.np_e05327a02fce, // Nördliche Krone (CrB)
        floatArrayOf(0.187f, 0.276f, 0.251f, 0.841f, 0.403f, 1.000f, 0.535f, 0.958f, 0.689f, 0.876f, 0.813f, 0.419f, 0.713f, 0.000f),
        floatArrayOf(0.14f, 0.25f, 0.19f, 0.29f, 0.50f, 0.31f, 0.25f),
        intArrayOf(0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6)),
    c(R.string.np_f0aa6e3f04ba, // Oktant (Oct)
        floatArrayOf(0.435f, 0.142f, 0.465f, 1.000f, 0.565f, 0.000f),
        floatArrayOf(0.25f, 0.23f, 0.30f),
        intArrayOf(0, 1, 0, 2, 1, 2)),
    c(R.string.np_942c74190fa9, // Orion (Ori)
        floatArrayOf(0.350f, 0.200f, 0.381f, 0.001f, 0.416f, 0.000f, 0.366f, 0.183f, 0.384f, 0.354f, 0.410f, 0.429f, 0.462f, 0.736f, 0.484f, 0.348f, 0.520f, 0.465f, 0.435f, 1.000f, 0.479f, 0.711f, 0.495f, 0.681f, 0.650f, 0.442f, 0.523f, 0.751f, 0.646f, 0.487f, 0.647f, 0.378f, 0.560f, 0.948f, 0.635f, 0.591f, 0.631f, 0.338f, 0.619f, 0.615f, 0.625f, 0.228f, 0.594f, 0.167f),
        floatArrayOf(0.21f, 0.18f, 0.21f, 0.21f, 0.25f, 0.74f, 0.57f, 0.35f, 0.58f, 0.52f, 0.57f, 0.50f, 0.37f, 0.35f, 0.31f, 0.22f, 0.78f, 0.31f, 0.18f, 0.20f, 0.26f, 0.18f),
        intArrayOf(0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 5, 7, 5, 8, 6, 9, 6, 10, 7, 8, 8, 11, 8, 12, 10, 11, 11, 13, 12, 14, 12, 15, 13, 16, 14, 17, 15, 18, 17, 19, 18, 20, 20, 21)),
    c(R.string.np_9bd102a5cb9c, // Paradiesvogel (Aps)
        floatArrayOf(0.000f, 0.103f, 0.118f, 0.613f, 0.228f, 0.514f, 1.000f, 0.897f),
        floatArrayOf(0.24f, 0.29f, 0.18f, 0.29f),
        intArrayOf(0, 1, 0, 2, 1, 3)),
    c(R.string.np_490e3d203abf, // Pegasus (Peg)
        floatArrayOf(0.188f, 0.622f, 0.245f, 0.098f, 0.477f, 0.662f, 0.488f, 0.195f, 0.570f, 0.826f, 0.538f, 0.325f, 0.564f, 0.120f, 0.704f, 1.000f, 0.551f, 0.362f, 0.680f, 0.000f, 0.812f, 0.850f, 0.698f, 0.288f, 0.784f, 0.260f),
        floatArrayOf(0.42f, 0.52f, 0.47f, 0.47f, 0.35f, 0.33f, 0.41f, 0.33f, 0.27f, 0.23f, 0.48f, 0.30f, 0.25f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 3, 2, 4, 3, 5, 3, 6, 4, 7, 5, 8, 6, 9, 7, 10, 8, 11, 11, 12)),
    c(R.string.np_05560de13718, // Pendeluhr (Hor)
        floatArrayOf(0.310f, 0.000f, 0.676f, 0.361f, 0.690f, 0.449f, 0.675f, 0.543f, 0.601f, 0.787f, 0.612f, 1.000f),
        floatArrayOf(0.29f, 0.08f, 0.09f, 0.11f, 0.12f, 0.14f),
        intArrayOf(0, 1, 1, 2, 2, 3, 3, 4, 4, 5)),
    c(R.string.np_78eee753cfee, // Perseus (Per)
        floatArrayOf(0.271f, 0.218f, 0.275f, 0.299f, 0.305f, 0.227f, 0.293f, 0.333f, 0.373f, 0.346f, 0.313f, 0.656f, 0.431f, 0.264f, 0.301f, 0.830f, 0.489f, 0.622f, 0.476f, 0.270f, 0.484f, 0.108f, 0.314f, 1.000f, 0.480f, 0.464f, 0.503f, 0.708f, 0.515f, 0.132f, 0.552f, 0.268f, 0.518f, 0.000f, 0.354f, 0.987f, 0.729f, 0.107f),
        floatArrayOf(0.19f, 0.25f, 0.23f, 0.27f, 0.40f, 0.41f, 0.56f, 0.27f, 0.52f, 0.26f, 0.41f, 0.42f, 0.29f, 0.36f, 0.28f, 0.25f, 0.30f, 0.29f, 0.27f),
        intArrayOf(0, 1, 0, 2, 1, 3, 3, 4, 4, 5, 4, 6, 5, 7, 5, 8, 6, 9, 6, 10, 7, 11, 8, 12, 8, 13, 9, 12, 9, 14, 9, 15, 10, 14, 10, 16, 11, 17, 14, 16, 15, 18)),
    c(R.string.np_70a8a64fe0a3, // Pfau (Pav)
        floatArrayOf(0.167f, 0.697f, 0.282f, 0.000f, 0.295f, 0.637f, 0.399f, 0.577f, 0.452f, 1.000f, 0.607f, 0.629f, 0.626f, 0.909f, 0.640f, 0.310f, 0.774f, 0.471f, 0.743f, 0.305f, 0.833f, 0.590f),
        floatArrayOf(0.24f, 0.54f, 0.34f, 0.33f, 0.27f, 0.21f, 0.27f, 0.24f, 0.22f, 0.22f, 0.32f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 3, 3, 4, 3, 5, 3, 6, 3, 7, 5, 8, 7, 9, 8, 9, 8, 10)),
    c(R.string.np_6da8ccec1ec5, // Pfeil (Sge)
        floatArrayOf(0.007f, 0.000f, 0.606f, 0.483f, 0.943f, 1.000f, 0.993f, 0.735f),
        floatArrayOf(0.33f, 0.31f, 0.21f, 0.21f),
        intArrayOf(0, 1, 1, 2, 1, 3)),
    c(R.string.np_3e978fbf8aad, // Phoenix (Phe)
        floatArrayOf(0.250f, 0.079f, 0.253f, 0.534f, 0.398f, 0.327f, 0.395f, 1.000f, 0.657f, 0.000f, 0.750f, 0.299f),
        floatArrayOf(0.35f, 0.28f, 0.36f, 0.27f, 0.48f, 0.28f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 3, 2, 4, 2, 5, 4, 5)),
    c(R.string.np_4a87fe0b32d0, // Rabe (Crv)
        floatArrayOf(0.336f, 0.840f, 0.387f, 0.000f, 0.644f, 0.742f, 0.574f, 0.124f, 0.664f, 1.000f),
        floatArrayOf(0.45f, 0.41f, 0.40f, 0.46f, 0.26f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 3, 2, 4)),
    c(R.string.np_e8de6e5b9867, // Schiffskompass (Pyx)
        floatArrayOf(0.328f, 0.000f, 0.388f, 0.435f, 0.415f, 0.603f, 0.672f, 1.000f),
        floatArrayOf(0.26f, 0.31f, 0.27f, 0.51f),
        intArrayOf(0, 1, 1, 2, 2, 3)),
    c(R.string.np_8de582b5fe89, // Schild (Sct)
        floatArrayOf(0.398f, 0.000f, 0.455f, 0.438f, 0.535f, 0.356f, 0.602f, 1.000f),
        floatArrayOf(0.24f, 0.17f, 0.29f, 0.18f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 3)),
    c(R.string.np_b023143794e3, // Schlange (Ser)
        floatArrayOf(0.162f, 0.416f, 0.303f, 0.641f, 0.382f, 0.840f, 0.454f, 1.000f, 0.542f, 0.999f, 0.715f, 0.654f, 0.793f, 0.648f, 0.788f, 0.432f, 0.808f, 0.377f, 0.838f, 0.260f, 0.801f, 0.126f, 0.769f, 0.123f, 0.814f, 0.000f, 0.792f, 0.049f),
        floatArrayOf(0.18f, 0.37f, 0.36f, 0.33f, 0.48f, 0.44f, 0.33f, 0.31f, 0.45f, 0.29f, 0.31f, 0.29f, 0.20f, 0.25f),
        intArrayOf(0, 1, 1, 2, 2, 3, 3, 4, 5, 6, 6, 7, 7, 8, 8, 9, 9, 10, 10, 11, 10, 12, 11, 13, 12, 13)),
    c(R.string.np_3408cacd3f6f, // Schlangenträger (Oph)
        floatArrayOf(0.366f, 0.534f, 0.391f, 0.243f, 0.402f, 0.199f, 0.423f, 0.000f, 0.492f, 0.660f, 0.523f, 0.085f, 0.465f, 0.877f, 0.574f, 0.545f, 0.592f, 0.261f, 0.453f, 1.000f, 0.588f, 0.681f, 0.598f, 0.496f, 0.634f, 0.392f, 0.598f, 0.724f, 0.623f, 0.414f, 0.605f, 0.762f, 0.600f, 0.842f),
        floatArrayOf(0.36f, 0.30f, 0.43f, 0.52f, 0.48f, 0.37f, 0.36f, 0.46f, 0.29f, 0.23f, 0.23f, 0.18f, 0.44f, 0.24f, 0.37f, 0.20f, 0.19f),
        intArrayOf(0, 1, 1, 2, 2, 3, 2, 4, 3, 5, 4, 6, 4, 7, 5, 7, 5, 8, 6, 9, 7, 10, 7, 11, 8, 12, 10, 13, 11, 14, 12, 14, 13, 15, 15, 16)),
    c(R.string.np_66d7bf27fbe6, // Schwan (Cyg)
        floatArrayOf(0.301f, 0.898f, 0.385f, 0.489f, 0.410f, 0.773f, 0.442f, 0.343f, 0.499f, 0.540f, 0.521f, 0.256f, 0.615f, 0.345f, 0.699f, 1.000f, 0.646f, 0.078f, 0.675f, 0.000f),
        floatArrayOf(0.37f, 0.27f, 0.47f, 0.63f, 0.50f, 0.27f, 0.42f, 0.39f, 0.30f, 0.29f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 4, 3, 4, 3, 5, 4, 6, 4, 7, 5, 8, 6, 8, 8, 9)),
    c(R.string.np_25d75ea43ad5, // Schütze (Sgr)
        floatArrayOf(0.292f, 0.000f, 0.365f, 0.164f, 0.395f, 0.199f, 0.433f, 0.164f, 0.388f, 0.513f, 0.413f, 0.627f, 0.450f, 0.436f, 0.501f, 0.471f, 0.608f, 0.867f, 0.596f, 0.392f, 0.629f, 0.627f, 0.638f, 1.000f, 0.708f, 0.671f, 0.680f, 0.169f),
        floatArrayOf(0.28f, 0.42f, 0.30f, 0.33f, 0.36f, 0.45f, 0.53f, 0.38f, 0.56f, 0.42f, 0.44f, 0.39f, 0.40f, 0.29f),
        intArrayOf(0, 1, 1, 2, 1, 3, 2, 3, 4, 5, 4, 6, 5, 7, 5, 8, 6, 7, 7, 9, 7, 10, 8, 10, 8, 11, 8, 12, 9, 10, 9, 13, 10, 12)),
    c(R.string.np_98d340af233a, // Segel (Vel)
        floatArrayOf(0.098f, 0.717f, 0.225f, 0.151f, 0.362f, 0.968f, 0.478f, 0.000f, 0.517f, 0.986f, 0.605f, 0.211f, 0.684f, 1.000f, 0.902f, 0.586f),
        floatArrayOf(0.44f, 0.29f, 0.33f, 0.32f, 0.47f, 0.50f, 0.54f, 0.57f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 4, 3, 5, 4, 6, 5, 7, 6, 7)),
    c(R.string.np_908be497bbfe, // Sextant (Sex)
        floatArrayOf(0.225f, 0.034f, 0.237f, 0.305f, 0.551f, 0.000f, 0.775f, 1.000f),
        floatArrayOf(0.12f, 0.11f, 0.20f, 0.12f),
        intArrayOf(0, 1, 0, 2, 2, 3)),
    c(R.string.np_25b0f2d37e76, // Skorpion (Sco)
        floatArrayOf(0.277f, 0.765f, 0.340f, 0.748f, 0.351f, 0.754f, 0.310f, 0.839f, 0.294f, 0.891f, 0.339f, 1.000f, 0.427f, 0.989f, 0.488f, 0.946f, 0.497f, 0.766f, 0.503f, 0.611f, 0.562f, 0.362f, 0.590f, 0.290f, 0.626f, 0.258f, 0.723f, 0.145f, 0.706f, 0.019f, 0.721f, 0.296f, 0.676f, 0.000f, 0.723f, 0.428f),
        floatArrayOf(0.37f, 0.58f, 0.44f, 0.48f, 0.40f, 0.55f, 0.36f, 0.32f, 0.40f, 0.49f, 0.42f, 0.66f, 0.41f, 0.49f, 0.46f, 0.41f, 0.27f, 0.28f),
        intArrayOf(0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8, 8, 9, 9, 10, 10, 11, 11, 12, 12, 13, 13, 14, 13, 15, 14, 16, 15, 17)),
    c(R.string.np_66d04bb8d904, // Steinbock (Cap)
        floatArrayOf(0.150f, 0.252f, 0.206f, 0.285f, 0.233f, 0.481f, 0.469f, 0.312f, 0.315f, 0.683f, 0.850f, 0.000f, 0.571f, 1.000f, 0.821f, 0.159f, 0.613f, 0.885f),
        floatArrayOf(0.42f, 0.31f, 0.20f, 0.26f, 0.30f, 0.32f, 0.25f, 0.39f, 0.25f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 4, 3, 5, 4, 6, 5, 7, 6, 8, 7, 8)),
    c(R.string.np_c6f229c6bcc6, // Stier (Tau)
        floatArrayOf(0.251f, 0.256f, 0.480f, 0.451f, 0.506f, 0.473f, 0.539f, 0.482f, 0.527f, 0.418f, 0.609f, 0.586f, 0.507f, 0.362f, 0.739f, 0.671f, 0.305f, 0.000f, 0.602f, 0.806f, 0.708f, 1.000f, 0.749f, 0.695f),
        floatArrayOf(0.40f, 0.68f, 0.35f, 0.31f, 0.30f, 0.35f, 0.33f, 0.30f, 0.58f, 0.28f, 0.23f, 0.32f),
        intArrayOf(0, 1, 1, 2, 2, 3, 3, 4, 3, 5, 4, 6, 5, 7, 6, 8, 7, 9, 10, 11)),
    c(R.string.np_acb9920fa14f, // Südliche Krone (CrA)
        floatArrayOf(0.216f, 0.419f, 0.222f, 0.156f, 0.244f, 0.629f, 0.271f, 0.000f, 0.784f, 1.000f),
        floatArrayOf(0.25f, 0.25f, 0.19f, 0.24f, 0.18f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 4)),
    c(R.string.np_c2dc1ab11e98, // Südlicher Fisch (PsA)
        floatArrayOf(0.000f, 0.437f, 0.036f, 0.848f, 0.234f, 0.047f, 0.084f, 0.889f, 0.681f, 0.896f, 0.368f, 0.793f, 0.974f, 0.642f, 1.000f, 0.953f),
        floatArrayOf(0.64f, 0.24f, 0.24f, 0.21f, 0.20f, 0.23f, 0.13f, 0.22f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 4, 3, 5, 4, 5, 4, 6, 4, 7, 6, 7)),
    c(R.string.np_307ec9800e11, // Südliches Dreieck (TrA)
        floatArrayOf(0.202f, 1.000f, 0.553f, 0.000f, 0.798f, 0.892f, 0.691f, 0.480f),
        floatArrayOf(0.55f, 0.42f, 0.42f, 0.25f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 3)),
    c(R.string.np_daaf2c028d86, // Tafelberg (Men)
        floatArrayOf(0.182f, 1.000f, 0.818f, 0.000f),
        floatArrayOf(0.12f, 0.09f),
        intArrayOf(0, 1)),
    c(R.string.np_4b4498a15d5a, // Taube (Col)
        floatArrayOf(0.240f, 0.000f, 0.495f, 0.179f, 0.561f, 0.231f, 0.484f, 1.000f, 0.677f, 0.052f, 0.760f, 0.212f),
        floatArrayOf(0.29f, 0.22f, 0.38f, 0.27f, 0.45f, 0.29f),
        intArrayOf(0, 1, 1, 2, 2, 3, 2, 4, 4, 5)),
    c(R.string.np_9c3b2b048f72, // Teleskop (Tel)
        floatArrayOf(0.281f, 1.000f, 0.319f, 0.000f, 0.719f, 0.004f),
        floatArrayOf(0.25f, 0.33f, 0.20f),
        intArrayOf(0, 1, 1, 2)),
    c(R.string.np_62c3bfadc1c1, // Tukan (Tuc)
        floatArrayOf(0.025f, 0.744f, 0.126f, 0.955f, 0.541f, 0.000f, 0.260f, 1.000f, 0.975f, 0.415f, 0.843f, 0.991f),
        floatArrayOf(0.22f, 0.24f, 0.27f, 0.20f, 0.42f, 0.20f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 4, 3, 5, 4, 5)),
    c(R.string.np_d233ab587a95, // Waage (Lib)
        floatArrayOf(0.377f, 1.000f, 0.384f, 0.918f, 0.385f, 0.269f, 0.484f, 0.000f, 0.623f, 0.334f, 0.547f, 0.778f),
        floatArrayOf(0.31f, 0.32f, 0.28f, 0.45f, 0.43f, 0.37f),
        intArrayOf(0, 1, 1, 2, 2, 3, 2, 4, 3, 4, 4, 5)),
    c(R.string.np_fc644958f18c, // Walfisch (Cet)
        floatArrayOf(0.176f, 0.209f, 0.185f, 0.039f, 0.252f, 0.241f, 0.244f, 0.000f, 0.267f, 0.341f, 0.310f, 0.062f, 0.345f, 0.452f, 0.451f, 0.698f, 0.478f, 0.893f, 0.555f, 0.629f, 0.715f, 1.000f, 0.616f, 0.702f, 0.824f, 0.679f),
        floatArrayOf(0.46f, 0.17f, 0.34f, 0.23f, 0.26f, 0.23f, 0.00f, 0.30f, 0.33f, 0.32f, 0.53f, 0.34f, 0.33f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 4, 2, 5, 3, 5, 4, 6, 6, 7, 7, 8, 7, 9, 8, 10, 9, 11, 10, 12, 11, 12)),
    c(R.string.np_814f2c483d35, // Wassermann (Aqr)
        floatArrayOf(0.108f, 0.961f, 0.126f, 0.468f, 0.142f, 0.329f, 0.174f, 1.000f, 0.243f, 0.752f, 0.251f, 0.392f, 0.267f, 0.653f, 0.425f, 0.400f, 0.482f, 0.075f, 0.385f, 0.000f, 0.403f, 0.122f, 0.654f, 0.312f, 0.367f, 0.062f, 0.474f, 0.667f, 0.892f, 0.518f, 0.335f, 0.066f),
        floatArrayOf(0.27f, 0.21f, 0.24f, 0.31f, 0.36f, 0.30f, 0.26f, 0.24f, 0.41f, 0.16f, 0.29f, 0.41f, 0.31f, 0.23f, 0.30f, 0.26f),
        intArrayOf(0, 1, 1, 2, 1, 3, 1, 4, 2, 5, 4, 6, 5, 6, 5, 7, 7, 8, 8, 9, 8, 10, 8, 11, 9, 12, 10, 12, 11, 13, 11, 14, 12, 15)),
    c(R.string.np_8b3d00eeb6f0, // Wasserschlange (Hya)
        floatArrayOf(0.063f, 1.000f, 0.283f, 0.744f, 0.428f, 0.552f, 0.616f, 0.635f, 0.647f, 0.586f, 0.676f, 0.437f, 0.693f, 0.368f, 0.709f, 0.337f, 0.745f, 0.344f, 0.769f, 0.281f, 0.777f, 0.292f, 0.798f, 0.318f, 0.838f, 0.233f, 0.820f, 0.123f, 0.865f, 0.070f, 0.902f, 0.010f, 0.919f, 0.000f, 0.937f, 0.010f, 0.933f, 0.051f, 0.924f, 0.050f, 0.916f, 0.010f),
        floatArrayOf(0.21f, 0.37f, 0.40f, 0.23f, 0.33f, 0.21f, 0.26f, 0.39f, 0.29f, 0.32f, 0.19f, 0.25f, 0.53f, 0.28f, 0.28f, 0.39f, 0.35f, 0.25f, 0.21f, 0.23f, 0.22f),
        intArrayOf(0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 6, 7, 7, 8, 8, 9, 9, 10, 10, 11, 11, 12, 12, 13, 13, 14, 14, 15, 15, 16, 16, 17, 17, 18, 18, 19, 19, 20)),
    c(R.string.np_b3ae0a718dee, // Widder (Ari)
        floatArrayOf(0.146f, 0.000f, 0.675f, 0.502f, 0.837f, 0.817f, 0.854f, 1.000f),
        floatArrayOf(0.32f, 0.53f, 0.45f, 0.28f),
        intArrayOf(0, 1, 1, 2, 2, 3)),
    c(R.string.np_b81bf9936f78, // Winkelmaß (Nor)
        floatArrayOf(0.318f, 0.485f, 0.436f, 1.000f, 0.642f, 0.000f, 0.682f, 0.819f),
        floatArrayOf(0.21f, 0.27f, 0.17f, 0.18f),
        intArrayOf(0, 1, 0, 2, 1, 3, 2, 3)),
    c(R.string.np_5b7c6cb41497, // Wolf (Lup)
        floatArrayOf(0.324f, 0.270f, 0.360f, 0.000f, 0.448f, 0.403f, 0.510f, 0.135f, 0.544f, 1.000f, 0.505f, 0.592f, 0.512f, 0.373f, 0.676f, 0.765f, 0.614f, 0.517f),
        floatArrayOf(0.34f, 0.27f, 0.43f, 0.32f, 0.35f, 0.35f, 0.37f, 0.49f, 0.44f),
        intArrayOf(0, 1, 0, 2, 0, 3, 0, 4, 1, 3, 2, 5, 2, 6, 4, 5, 4, 7, 6, 8)),
    c(R.string.np_fc12c0cf2191, // Zentaur (Cen)
        floatArrayOf(0.193f, 0.292f, 0.271f, 0.254f, 0.391f, 0.215f, 0.364f, 0.185f, 0.394f, 0.318f, 0.307f, 0.072f, 0.407f, 0.409f, 0.352f, 0.000f, 0.418f, 0.195f, 0.456f, 0.637f, 0.618f, 0.489f, 0.478f, 0.104f, 0.408f, 0.914f, 0.651f, 0.552f, 0.514f, 0.000f, 0.332f, 0.967f, 0.687f, 0.656f, 0.704f, 0.600f, 0.648f, 0.152f, 0.744f, 1.000f, 0.807f, 0.844f),
        floatArrayOf(0.38f, 0.49f, 0.29f, 0.22f, 0.28f, 0.26f, 0.46f, 0.53f, 0.35f, 0.49f, 0.51f, 0.28f, 0.72f, 0.28f, 0.43f, 0.80f, 0.27f, 0.46f, 0.18f, 0.12f, 0.28f),
        intArrayOf(0, 1, 1, 2, 2, 3, 2, 4, 3, 5, 4, 6, 5, 7, 6, 8, 6, 9, 6, 10, 7, 8, 8, 11, 9, 10, 9, 12, 10, 13, 11, 14, 12, 15, 13, 16, 13, 17, 14, 18, 16, 19, 17, 20)),
    c(R.string.np_ef47aea3ab15, // Zirkel (Cir)
        floatArrayOf(0.333f, 0.087f, 0.667f, 1.000f, 0.386f, 0.000f),
        floatArrayOf(0.20f, 0.38f, 0.26f),
        intArrayOf(0, 1, 1, 2)),
    c(R.string.np_40f030053a88, // Zwillinge (Gem)
        floatArrayOf(0.252f, 0.435f, 0.298f, 0.324f, 0.254f, 0.262f, 0.348f, 0.288f, 0.370f, 0.564f, 0.418f, 0.177f, 0.376f, 0.823f, 0.449f, 0.634f, 0.311f, 0.086f, 0.502f, 0.000f, 0.548f, 0.417f, 0.548f, 1.000f, 0.585f, 0.829f, 0.626f, 0.643f, 0.654f, 0.530f, 0.695f, 0.524f, 0.748f, 0.478f),
        floatArrayOf(0.32f, 0.26f, 0.65f, 0.30f, 0.33f, 0.21f, 0.32f, 0.27f, 0.59f, 0.32f, 0.39f, 0.35f, 0.54f, 0.25f, 0.42f, 0.36f, 0.25f),
        intArrayOf(0, 1, 1, 2, 1, 3, 1, 4, 3, 5, 4, 6, 4, 7, 5, 8, 5, 9, 5, 10, 6, 11, 7, 12, 10, 13, 10, 14, 14, 15, 15, 16))
)
