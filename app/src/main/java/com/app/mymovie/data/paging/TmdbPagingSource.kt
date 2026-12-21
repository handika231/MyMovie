package com.app.mymovie.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.app.mymovie.core.error.AppException
import com.app.mymovie.core.error.ErrorMapper
import com.app.mymovie.data.remote.dto.PagedDto

abstract class TmdbPagingSource<Dto, Item : Any>(private val errorMapper: ErrorMapper) :
    PagingSource<Int, Item>() {
    private val loadedKeys = mutableSetOf<Any>()

    protected abstract suspend fun fetch(page: Int): PagedDto<Dto>

    protected abstract fun toItem(dto: Dto): Item?

    protected abstract fun keyOf(item: Item): Any

    override fun getRefreshKey(state: PagingState<Int, Item>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Item> {
        val page = params.key ?: FIRST_PAGE
        val response =
            try {
                errorMapper.call { fetch(page) }
            } catch (e: AppException) {
                return LoadResult.Error(e)
            }
        val results = response.results.orEmpty()
        val items =
            results
                .mapNotNull(::toItem)
                .filter { loadedKeys.add(keyOf(it)) }
        val lastPage = minOf(response.totalPages ?: MAX_PAGE, MAX_PAGE)
        return LoadResult.Page(
            data = items,
            prevKey = null,
            nextKey = if (results.isEmpty() || page >= lastPage) null else page + 1
        )
    }

    companion object {
        const val FIRST_PAGE = 1

        const val MAX_PAGE = 500

        const val PAGE_SIZE = 20
    }
}
