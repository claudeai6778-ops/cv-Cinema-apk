package com.example.data.remote

import com.squareup.moshi.Json

data class ArchiveSearchResponse(
  val response: ArchiveSearchBody?
)

data class ArchiveSearchBody(
  val numFound: Int = 0,
  val docs: List<ArchiveDoc> = emptyList()
)

data class ArchiveDoc(
  val identifier: String? = null,
  val title: String? = null,
  val description: Any? = null,
  val year: Any? = null,
  val creator: Any? = null,
  val downloads: Long? = null,
  @Json(name = "avg_rating") val avgRating: Double? = null,
  val runtime: String? = null
)

data class ArchiveMetadataResponse(
  val files: List<ArchiveFile> = emptyList(),
  val metadata: ArchiveItemMetadata? = null
)

data class ArchiveFile(
  val name: String? = null,
  val format: String? = null,
  val size: String? = null,
  val length: String? = null,
  val source: String? = null
)

data class ArchiveItemMetadata(
  val identifier: String? = null,
  val title: String? = null,
  val description: Any? = null,
  val creator: Any? = null,
  val year: Any? = null
)
