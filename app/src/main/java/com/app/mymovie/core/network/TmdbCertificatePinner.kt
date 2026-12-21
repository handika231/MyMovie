package com.app.mymovie.core.network

import okhttp3.CertificatePinner

const val TMDB_API_HOST = "api.themoviedb.org"

val tmdbCertificatePinner: CertificatePinner =
    CertificatePinner
        .Builder()
        .add(
            TMDB_API_HOST,
            "sha256/++MBgDH5WGvL9Bcn5Be30cRcL0f5O+NyoXuWtQdX1aI=",
            "sha256/f0KW/FtqTjs108NpYj42SrGvOB2PpxIVM8nWxjPqJGE=",
            "sha256/NqvDJlas/GRcYbcWE8S/IceH9cq77kg0jVhZeAPXq8k=",
            "sha256/9+ze1cZgR9KO1kZrVDxA4HQ6voHRCSVNz4RdTCx4U8U=",
            "sha256/KwccWaCgrnaw6tsrrSO61FgLacNgG2MMLq8GE6+oP5I="
        ).build()
