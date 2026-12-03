THETA_PAIRS <- list(
  AT = c("A", "T"), AG = c("A", "G"), AC = c("A", "C"),
  TG = c("T", "G"), TC = c("T", "C"), GC = c("G", "C")
)

ALPHABETS <- list(
  RY = c(A = "R", G = "R", C = "Y", T = "Y"),
  MK = c(A = "M", C = "M", G = "K", T = "K"),
  WS = c(A = "W", T = "W", C = "S", G = "S")
)

read_sequences <- function(file) {
  set <- Biostrings::readDNAStringSet(filepath = file, format = "fasta")
  seqs <- as.character(set)
  names(seqs) <- sub("\\s.*$", "", names(set))
  seqs
}

nucleotide_probabilities <- function(seq, l) {
  m <- nchar(seq) %/% l
  if (m == 0) stop(sprintf("Длина последовательности (%d) меньше длины блока l = %d", nchar(seq), l))
  blocks <- substring(seq, (seq_len(m) - 1) * l + 1, seq_len(m) * l)
  counts <- vapply(strsplit(blocks, ""), function(ch) c(A = sum(ch == "A"), C = sum(ch == "C"), T = sum(ch == "T"), G = sum(ch == "G")), numeric(4))
  t(counts) / l
}

theta <- function(P, pair) mean(abs(P[, pair[1]] - P[, pair[2]]))

binary_sequences <- function(seq, alphabet) {
  symbols <- unname(ALPHABETS[[alphabet]][unlist(strsplit(seq, ""))])
  windows <- paste0(symbols[-length(symbols)], symbols[-1])
  letters <- unique(ALPHABETS[[alphabet]])
  combos <- as.vector(t(outer(letters, letters, paste0)))
  setNames(lapply(combos, function(cmb) as.integer(windows == cmb & !is.na(windows))), paste0("h", combos))
}

partial_sum_entropy <- function(x) {
  s <- cumsum(x)
  z <- sum(s)
  if (z == 0) return(0)
  p <- s / z
  p <- p[p > 0]
  -sum(p * log2(p))
}

local_frequencies <- function(x) {
  ones <- which(x == 1)
  out <- numeric(length(x))
  out[ones] <- 1 / diff(c(0, ones))
  out
}

vectorize <- function(id, seq, l, pairs, alphabets) {
  P <- nucleotide_probabilities(seq, l)
  bits <- unlist(lapply(alphabets, function(a) binary_sequences(seq, a)), recursive = FALSE)
  list(
    id = id,
    length = nchar(seq),
    blocks = nrow(P),
    theta = setNames(lapply(pairs, function(p) theta(P, THETA_PAIRS[[p]])), paste0("theta", pairs)),
    entropy = lapply(bits, partial_sum_entropy),
    entropyLocal = lapply(bits, function(x) partial_sum_entropy(local_frequencies(x)))
  )
}

run <- function(params) {
  l <- as.integer(params$blockLength)
  if (is.na(l) || l < 1) stop("Длина блока l должна быть положительным целым числом")
  pairs <- unlist(params$thetaPairs)
  alphabets <- unlist(params$alphabets)
  if (length(pairs) == 0 || !all(pairs %in% names(THETA_PAIRS))) stop("Выберите корреляционные факторы из AT, AG, AC, TG, TC, GC")
  if (length(alphabets) == 0 || !all(alphabets %in% names(ALPHABETS))) stop("Выберите энтропийные группы из RY, MK, WS")
  ids <- trimws(unlist(strsplit(paste(unlist(params$ids), collapse = ","), "[,;[:space:]]+")))
  ids <- unique(ids[ids != ""])
  if (length(ids) == 0) stop("Не заданы идентификаторы последовательностей")
  seqs <- read_sequences(params$fasta)
  missing <- setdiff(ids, names(seqs))
  if (length(missing) > 0) stop(sprintf("В FASTA-файле не найдены последовательности: %s", paste(missing, collapse = ", ")))
  list(
    blockLength = l,
    thetaPairs = I(pairs),
    alphabets = I(alphabets),
    sequences = lapply(ids, function(id) vectorize(id, toupper(seqs[[id]]), l, pairs, alphabets))
  )
}
