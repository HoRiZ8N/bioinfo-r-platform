MAX_MATRIX_CELLS <- 250000
NUCLEOTIDES <- c("A", "G", "C", "T")

substitution_matrix <- function(match, mismatch) {
  S <- matrix(mismatch, 4, 4, dimnames = list(NUCLEOTIDES, NUCLEOTIDES))
  diag(S) <- match
  S
}

normalize_sequence <- function(x, label) {
  s <- toupper(gsub("\\s", "", paste(x, collapse = "")))
  if (nchar(s) == 0 || !grepl("^[ACGT]+$", s)) stop(sprintf("%s должна состоять из символов A, C, G, T", label))
  s
}

read_pair <- function(file) {
  text <- toupper(paste(readLines(file, warn = FALSE), collapse = "\n"))
  tokens <- regmatches(text, gregexpr("[ACGT]{2,}", text))[[1]]
  if (length(tokens) < 2) stop("В файле данных должно быть две нуклеотидные последовательности")
  pair <- tokens[1:2]
  pair[order(nchar(pair))]
}

smith_waterman <- function(query, reference, S, gap) {
  q <- unlist(strsplit(query, ""))
  r <- unlist(strsplit(reference, ""))
  n <- length(q)
  m <- length(r)
  F <- matrix(0, n + 1, m + 1, dimnames = list(c("", q), c("", r)))
  for (i in 2:(n + 1)) {
    for (j in 2:(m + 1)) {
      F[i, j] <- max(0, F[i - 1, j - 1] + S[q[i - 1], r[j - 1]], F[i - 1, j] + gap, F[i, j - 1] + gap)
    }
  }
  best <- which(F == max(F), arr.ind = TRUE)[1, ]
  i <- best[[1]]
  j <- best[[2]]
  top <- character(0)
  bottom <- character(0)
  path <- list(c(i - 1, j - 1))
  while (F[i, j] > 0) {
    if (abs(F[i, j] - (F[i - 1, j - 1] + S[q[i - 1], r[j - 1]])) < 1e-9) {
      top <- c(q[i - 1], top)
      bottom <- c(r[j - 1], bottom)
      i <- i - 1
      j <- j - 1
    } else if (abs(F[i, j] - (F[i - 1, j] + gap)) < 1e-9) {
      top <- c(q[i - 1], top)
      bottom <- c("-", bottom)
      i <- i - 1
    } else {
      top <- c("-", top)
      bottom <- c(r[j - 1], bottom)
      j <- j - 1
    }
    path <- c(path, list(c(i - 1, j - 1)))
  }
  list(
    F = F,
    score = max(F),
    query = top,
    reference = bottom,
    path = do.call(rbind, rev(path)),
    coords = list(queryStart = i, queryEnd = best[[1]] - 1, referenceStart = j, referenceEnd = best[[2]] - 1)
  )
}

run <- function(params) {
  if (!is.null(params$data) && nzchar(params$data)) {
    pair <- read_pair(params$data)
    query <- pair[1]
    reference <- pair[2]
  } else {
    query <- normalize_sequence(params$query, "Последовательность запроса")
    reference <- normalize_sequence(params$reference, "Последовательность референса")
  }
  match <- as.numeric(params$match)
  mismatch <- as.numeric(params$mismatch)
  gap <- as.numeric(params$gap)
  S <- substitution_matrix(match, mismatch)
  res <- smith_waterman(query, reference, S, gap)
  la <- length(res$query)
  matches <- sum(res$query == res$reference)
  gaps <- sum(res$query == "-" | res$reference == "-")
  include_matrix <- (nchar(query) + 1) * (nchar(reference) + 1) <= MAX_MATRIX_CELLS
  list(
    query = query,
    reference = reference,
    scoring = list(match = match, mismatch = mismatch, gap = gap),
    substitution = list(labels = NUCLEOTIDES, values = unname(S)),
    score = res$score,
    alignedQuery = paste(res$query, collapse = ""),
    alignedReference = paste(res$reference, collapse = ""),
    metrics = list(
      alignmentLength = la,
      queryLength = nchar(query),
      coverage = round(min(la / nchar(query), 1), 4),
      matches = matches,
      gaps = gaps,
      identityPercent = round(100 * matches / la, 2),
      gapPercent = round(100 * gaps / la, 2)
    ),
    coordinates = res$coords,
    matrix = if (include_matrix) list(rows = rownames(res$F), cols = colnames(res$F), values = unname(res$F)) else NULL,
    path = res$path
  )
}
