split_kmers <- function(read, k) {
  n <- nchar(read)
  if (n < k) return(character(0))
  substring(read, 1:(n - k + 1), k:n)
}

euler_path <- function(from, to) {
  nodes <- unique(c(from, to))
  balance <- table(factor(from, levels = nodes)) - table(factor(to, levels = nodes))
  starts <- nodes[balance == 1]
  ends <- nodes[balance == -1]
  if (any(abs(balance) > 1) || length(starts) > 1 || length(starts) != length(ends)) {
    stop("Эйлеров путь не существует: степени вершин графа не сбалансированы. Попробуйте другое k")
  }
  start <- if (length(starts) == 1) starts else from[1]
  adjacency <- split(seq_along(from), factor(from, levels = nodes))
  cursor <- setNames(rep(1L, length(nodes)), nodes)
  stack <- start
  path <- character(0)
  while (length(stack) > 0) {
    v <- stack[length(stack)]
    edges <- adjacency[[v]]
    if (cursor[[v]] <= length(edges)) {
      stack <- c(stack, to[edges[cursor[[v]]]])
      cursor[[v]] <- cursor[[v]] + 1L
    } else {
      path <- c(v, path)
      stack <- stack[-length(stack)]
    }
  }
  if (length(path) != length(from) + 1) {
    stop("Граф несвязный: эйлеров путь не проходит через все рёбра. Попробуйте другое k")
  }
  path
}

assemble <- function(path, k) {
  paste0(path[1], paste0(substr(path[-1], k - 1, k - 1), collapse = ""))
}

run <- function(params) {
  k <- as.integer(params$k)
  reads <- toupper(trimws(unlist(params$reads)))
  reads <- reads[reads != ""]
  if (length(reads) == 0) stop("Не заданы прочтения")
  if (any(!grepl("^[ACGT]+$", reads))) stop("Прочтения должны состоять только из символов A, C, G, T")
  if (is.na(k) || k < 2) stop("k должно быть целым числом не меньше 2")
  kmers <- unique(unlist(lapply(reads, split_kmers, k = k)))
  if (length(kmers) == 0) stop("Все прочтения короче k")
  from <- substr(kmers, 1, k - 1)
  to <- substr(kmers, 2, k)
  path <- euler_path(from, to)
  cyclic <- path[1] == path[length(path)]
  assembled <- assemble(path, k)
  genome <- if (cyclic) substr(assembled, 1, nchar(assembled) - (k - 1)) else assembled
  list(
    k = k,
    reads = I(reads),
    kmers = I(kmers),
    nodes = I(unique(c(from, to))),
    edges = data.frame(from = from, to = to, kmer = kmers),
    eulerPath = I(path),
    cyclic = cyclic,
    assembled = assembled,
    genome = genome,
    genomeLength = nchar(genome)
  )
}
