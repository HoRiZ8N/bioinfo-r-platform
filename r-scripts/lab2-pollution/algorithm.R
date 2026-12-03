parse_ids <- function(x, max_id = 332) {
  parts <- trimws(unlist(strsplit(paste(x, collapse = ","), ",")))
  parts <- parts[parts != ""]
  ids <- unlist(lapply(parts, function(p) {
    bounds <- suppressWarnings(as.integer(trimws(strsplit(p, ":")[[1]])))
    if (length(bounds) == 2) seq(bounds[1], bounds[2]) else bounds
  }))
  if (length(ids) == 0 || anyNA(ids) || any(ids < 1 | ids > max_id)) {
    stop(sprintf("Некорректный список источников: '%s'. Допустимы номера 1..%d, например 1:10 или 2, 4, 8", paste(x, collapse = ","), max_id))
  }
  unique(ids)
}

find_csv_dir <- function(path) {
  files <- list.files(path, pattern = "^[0-9]+\\.csv$", recursive = TRUE, full.names = TRUE)
  if (length(files) == 0) stop("В наборе данных не найдены CSV-файлы вида 001.csv")
  dirname(files[1])
}

read_monitor <- function(directory, id) {
  file <- file.path(directory, sprintf("%03d.csv", id))
  if (!file.exists(file)) stop(sprintf("Файл источника %03d.csv отсутствует в наборе данных", id))
  read.csv(file)
}

pollutantmean <- function(directory, pollutant, id = 1:332) {
  values <- unlist(lapply(id, function(i) read_monitor(directory, i)[[pollutant]]))
  mean(values, na.rm = TRUE)
}

complete <- function(directory, id = 1:332) {
  nobs <- vapply(id, function(i) sum(complete.cases(read_monitor(directory, i))), integer(1))
  data.frame(id = id, nobs = nobs)
}

source_stats <- function(directory, pollutant, id) {
  do.call(rbind, lapply(id, function(i) {
    values <- read_monitor(directory, i)[[pollutant]]
    observed <- values[!is.na(values)]
    data.frame(
      id = i,
      total = length(values),
      observed = length(observed),
      mean = if (length(observed) > 0) mean(observed) else NA_real_
    )
  }))
}

run <- function(params) {
  pollutant <- params$pollutant
  if (!pollutant %in% c("sulfate", "nitrate")) stop("Загрязнитель должен быть sulfate или nitrate")
  directory <- find_csv_dir(params$specdata)
  mean_ids <- parse_ids(params$meanIds)
  complete_ids <- parse_ids(params$completeIds)
  stats <- source_stats(directory, pollutant, mean_ids)
  list(
    pollutant = pollutant,
    meanIds = I(mean_ids),
    mean = round(pollutantmean(directory, pollutant, mean_ids), 3),
    observations = sum(stats$observed),
    perSource = stats,
    complete = complete(directory, complete_ids)
  )
}
