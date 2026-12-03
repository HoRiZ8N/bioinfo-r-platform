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

needleman_wunsch <- function(seq1, seq2, S, gap) {
  a <- unlist(strsplit(seq1, ""))
  b <- unlist(strsplit(seq2, ""))
  n <- length(b)
  m <- length(a)
  F <- matrix(0, n + 1, m + 1, dimnames = list(c("", b), c("", a)))
  F[, 1] <- (0:n) * gap + 0
  F[1, ] <- (0:m) * gap + 0
  for (i in 2:(n + 1)) {
    for (j in 2:(m + 1)) {
      F[i, j] <- max(F[i - 1, j - 1] + S[b[i - 1], a[j - 1]], F[i - 1, j] + gap, F[i, j - 1] + gap)
    }
  }
  i <- n + 1
  j <- m + 1
  top <- character(0)
  bottom <- character(0)
  path <- list(c(i - 1, j - 1))
  while (i > 1 || j > 1) {
    if (i > 1 && j > 1 && abs(F[i, j] - (F[i - 1, j - 1] + S[b[i - 1], a[j - 1]])) < 1e-9) {
      top <- c(a[j - 1], top)
      bottom <- c(b[i - 1], bottom)
      i <- i - 1
      j <- j - 1
    } else if (i > 1 && abs(F[i, j] - (F[i - 1, j] + gap)) < 1e-9) {
      top <- c("-", top)
      bottom <- c(b[i - 1], bottom)
      i <- i - 1
    } else {
      top <- c(a[j - 1], top)
      bottom <- c("-", bottom)
      j <- j - 1
    }
    path <- c(path, list(c(i - 1, j - 1)))
  }
  list(F = F, top = top, bottom = bottom, path = do.call(rbind, rev(path)))
}

run <- function(params) {
  seq1 <- normalize_sequence(params$seq1, "Последовательность 1")
  seq2 <- normalize_sequence(params$seq2, "Последовательность 2")
  match <- as.numeric(params$match)
  mismatch <- as.numeric(params$mismatch)
  gap <- as.numeric(params$gap)
  S <- substitution_matrix(match, mismatch)
  res <- needleman_wunsch(seq1, seq2, S, gap)
  matches <- sum(res$top == res$bottom)
  gaps <- sum(res$top == "-" | res$bottom == "-")
  len <- length(res$top)
  include_matrix <- (nchar(seq1) + 1) * (nchar(seq2) + 1) <= MAX_MATRIX_CELLS
  list(
    seq1 = seq1,
    seq2 = seq2,
    scoring = list(match = match, mismatch = mismatch, gap = gap),
    substitution = list(labels = NUCLEOTIDES, values = unname(S)),
    score = res$F[nrow(res$F), ncol(res$F)],
    alignedSeq1 = paste(res$top, collapse = ""),
    alignedSeq2 = paste(res$bottom, collapse = ""),
    length = len,
    matches = matches,
    mismatches = len - matches - gaps,
    gaps = gaps,
    identity = round(100 * matches / len, 2),
    matrix = if (include_matrix) list(rows = rownames(res$F), cols = colnames(res$F), values = unname(res$F)) else NULL,
    path = res$path
  )
}
